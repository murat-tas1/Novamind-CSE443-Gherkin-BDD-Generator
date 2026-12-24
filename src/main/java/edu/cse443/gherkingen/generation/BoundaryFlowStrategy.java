package edu.cse443.gherkingen.generation;

import edu.cse443.gherkingen.domain.ActionNode;
import edu.cse443.gherkingen.domain.ConditionKind;
import edu.cse443.gherkingen.domain.ConditionNode;
import edu.cse443.gherkingen.domain.EnglishGrammar;
import edu.cse443.gherkingen.domain.ExpectedBehaviorNode;
import edu.cse443.gherkingen.domain.GherkinScenario;
import edu.cse443.gherkingen.domain.RequirementModel;
import edu.cse443.gherkingen.domain.ScenarioType;
import edu.cse443.gherkingen.domain.SyntaxNode;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Scenarios for the value at a numeric limit and the value immediately below it (FR-32). A duration of the
 * response such as "for 15 minutes" is not a limit; "within 2 seconds" is.
 */
public final class BoundaryFlowStrategy extends AbstractFlowStrategy {

    private final Pattern timeLimit = Pattern.compile(
            "^(?:within|in less than|in under|no later than|for at most|for up to)\\s+(.+)$", Pattern.CASE_INSENSITIVE);

    /** Creates the strategy. */
    public BoundaryFlowStrategy() {
        super(ScenarioType.BOUNDARY);
    }

    @Override
    public boolean appliesTo(RequirementModel m) {
        return eventLimit(m).isPresent() || contextConditions(m).stream().anyMatch(c -> limit(c).isPresent())
                || separateConditions(m).stream().anyMatch(c -> limit(c).isPresent())
                || m.expectedBehaviors().stream().anyMatch(e -> !NumericLimit.inResponse(e.getResponse()).isEmpty())
                || m.conditions(ConditionKind.CONSTRAINT).stream().anyMatch(c -> timeLimit(c).isPresent());
    }

    @Override
    public List<GherkinScenario> buildScenarios(RequirementModel m, ScenarioBuilder b, StepPhraser p) {
        List<GherkinScenario> result = new ArrayList<>();
        eventLimit(m).ifPresent(l -> result.addAll(l.isCount() && m.trigger() != null
                ? RepeatedEvent.scenarios(m, b, p, l) : eventScenarios(m, b, p, l)));
        for (ConditionNode condition : contextConditions(m)) {
            limit(condition).ifPresent(l -> result.addAll(contextScenarios(m, b, p, condition, l)));
        }
        for (ConditionNode condition : separateConditions(m)) {
            limit(condition).ifPresent(l -> result.addAll(conditionScenarios(m, b, p, condition, l)));
        }
        for (ExpectedBehaviorNode behavior : m.expectedBehaviors()) {
            NumericLimit.inResponse(behavior.getResponse())
                    .forEach(l -> result.addAll(responseScenarios(m, b, p, behavior, l)));
        }
        for (ConditionNode constraint : m.conditions(ConditionKind.CONSTRAINT)) {
            timeLimit(constraint).ifPresent(l -> result.addAll(timeScenarios(m, b, p, constraint, l)));
        }
        return result;
    }

    private Optional<NumericLimit> eventLimit(RequirementModel m) {
        if (m.trigger() != null) {
            return NumericLimit.inCondition(EnglishGrammar.decapitalize(m.trigger().getEvent()));
        }
        return m.expectedBehaviors().isEmpty() ? NumericLimit.explicit(m.actions().get(0).getObject())
                : Optional.empty();
    }

    private Optional<NumericLimit> limit(ConditionNode condition) {
        return NumericLimit.inCondition(EnglishGrammar.decapitalize(condition.getExpression()));
    }

    private List<ConditionNode> separateConditions(RequirementModel m) {
        return hasSeparateCondition(m) ? m.conditions(ConditionKind.UNWANTED_CONDITION) : List.of();
    }

    private Optional<NumericLimit> timeLimit(ConditionNode constraint) {
        Matcher m = timeLimit.matcher(constraint.getExpression());
        return m.find() ? NumericLimit.explicit("at most " + m.group(1)) : Optional.empty();
    }

    /** Builds a scenario at the limit and one below it; {@code body} adds the steps. */
    private List<GherkinScenario> pair(ScenarioBuilder b, NumericLimit limit, TitleAt title, StepsAt body) {
        List<GherkinScenario> result = new ArrayList<>();
        for (boolean at : new boolean[] {true, false}) {
            boolean holds = at ? limit.holdsAtLimit() : limit.holdsBelowLimit();
            b.reset().type(ScenarioType.BOUNDARY).title(title.of(holds)
                    + (at ? " at the limit of " : " just below the limit of ") + limit.limitWithUnit());
            body.add(at, holds);
            result.add(b.build());
        }
        return result;
    }

    private interface TitleAt {
        String of(boolean holds);
    }

    private interface StepsAt {
        void add(boolean at, boolean holds);
    }

    private void result(RequirementModel m, ScenarioBuilder b, StepPhraser p, boolean holds) {
        if (holds) {
            thenExpected(m, b, p);
        } else {
            thenNotExpected(m, b, p);
        }
    }

    private String title(RequirementModel m, StepPhraser p, boolean holds) {
        if (m.expectedBehaviors().isEmpty()) {
            return p.operationName(m.actions().get(0).getVerb(), m.actions().get(0).getObject())
                    + (holds ? " succeeds" : " is rejected");
        }
        return p.responseTitle(m, !holds);
    }

    private List<GherkinScenario> eventScenarios(RequirementModel m, ScenarioBuilder b, StepPhraser p,
            NumericLimit limit) {
        return pair(b, limit, holds -> title(m, p, holds), (at, holds) -> {
            givenContext(m, b, p);
            String phrase = at ? limit.atLimit() : limit.belowLimit();
            if (m.trigger() != null) {
                b.when(phrase, eventSources(m));
            } else {
                ActionNode action = m.actions().get(0);
                b.when(p.userDoes(action, phrase), action);
            }
            result(m, b, p, holds);
        });
    }

    private List<GherkinScenario> contextScenarios(RequirementModel m, ScenarioBuilder b, StepPhraser p,
            ConditionNode condition, NumericLimit limit) {
        return pair(b, limit, holds -> title(m, p, holds), (at, holds) -> {
            givenContext(m, b, p, condition, at ? limit.atLimit() : limit.belowLimit());
            whenEvent(m, b, p);
            result(m, b, p, holds);
        });
    }

    private List<GherkinScenario> conditionScenarios(RequirementModel m, ScenarioBuilder b, StepPhraser p,
            ConditionNode condition, NumericLimit limit) {
        return pair(b, limit, holds -> title(m, p, holds), (at, holds) -> {
            givenContext(m, b, p);
            b.when(p.event(m.trigger(), null), m.trigger());
            b.when(limit.isCount() ? limit.eventWithoutCount() + " "
                    + limit.times(limit.repetitions() - (at ? 0 : 1)) : at ? limit.atLimit() : limit.belowLimit(),
                    condition);
            result(m, b, p, holds);
        });
    }

    private List<GherkinScenario> responseScenarios(RequirementModel m, ScenarioBuilder b, StepPhraser p,
            ExpectedBehaviorNode behavior, NumericLimit limit) {
        return pair(b, limit, holds -> "Value is " + (holds ? "accepted" : "rejected"), (at, holds) -> {
            givenContext(m, b, p);
            if (m.trigger() != null) {
                whenEvent(m, b, p);
            }
            b.when("the value to be checked is exactly " + (at ? limit.limitWithUnit() : limit.belowWithUnit()),
                    behavior);
            b.then(p.systemName(m) + " should treat the value as " + (holds ? "within" : "outside") + " the limit",
                    behavior);
        });
    }

    private List<GherkinScenario> timeScenarios(RequirementModel m, ScenarioBuilder b, StepPhraser p,
            ConditionNode constraint, NumericLimit limit) {
        ExpectedBehaviorNode behavior = m.expectedBehaviors().stream()
                .filter(e -> e.getSpan().end() <= constraint.getSpan().start())
                .reduce((first, second) -> second).orElse(m.expectedBehaviors().get(0));
        SyntaxNode[] sources = {behavior, constraint};
        return pair(b, limit, holds -> "Response is in time", (at, holds) -> {
            givenContext(m, b, p);
            whenEvent(m, b, p);
            String elapsed = at ? limit.limitWithUnit() : limit.belowWithUnit();
            b.when("exactly " + elapsed + (elapsed.matches("(?i)(1|one)\\s.*") ? " has" : " have") + " passed",
                    constraint);
            if (at) {
                b.then(p.completed(m, behavior), sources);
            } else {
                b.then("the time limit of " + limit.limitWithUnit() + " should not be exceeded yet", sources);
            }
        });
    }
}
