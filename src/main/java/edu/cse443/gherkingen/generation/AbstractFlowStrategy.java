package edu.cse443.gherkingen.generation;

import edu.cse443.gherkingen.domain.ActionNode;
import edu.cse443.gherkingen.domain.ConditionKind;
import edu.cse443.gherkingen.domain.ConditionNode;
import edu.cse443.gherkingen.domain.EnglishGrammar;
import edu.cse443.gherkingen.domain.ExpectedBehaviorNode;
import edu.cse443.gherkingen.domain.RequirementModel;
import edu.cse443.gherkingen.domain.ScenarioType;
import edu.cse443.gherkingen.domain.SyntaxNode;
import java.util.ArrayList;
import java.util.List;

/** Steps shared by several flows. */
abstract class AbstractFlowStrategy implements FlowStrategy {

    private final ScenarioType type;

    AbstractFlowStrategy(ScenarioType type) {
        this.type = type;
    }

    @Override
    public final ScenarioType type() {
        return type;
    }

    /** Returns states, optional features and preconditions in this order. */
    static List<ConditionNode> contextConditions(RequirementModel m) {
        List<ConditionNode> result = new ArrayList<>(m.conditions(ConditionKind.STATE));
        result.addAll(m.conditions(ConditionKind.FEATURE_OPTION));
        result.addAll(m.conditions(ConditionKind.PRECONDITION));
        return result;
    }

    /** Adds the Given steps; the actor supplies the context if no condition does (FR-26). */
    static void givenContext(RequirementModel m, ScenarioBuilder b, StepPhraser p) {
        givenContext(m, b, p, null, null);
    }

    /** Like {@link #givenContext}, but uses {@code text} for the condition {@code replaced}. */
    static void givenContext(RequirementModel m, ScenarioBuilder b, StepPhraser p, ConditionNode replaced,
            String text) {
        List<ConditionNode> conditions = contextConditions(m);
        if (conditions.isEmpty()) {
            b.given(p.actorContext(m), m.actor(), m.system());
        }
        for (ConditionNode condition : conditions) {
            b.given(condition == replaced ? text : p.context(condition), condition);
        }
    }

    /** Returns whether the unwanted condition is an additional event next to a separate trigger. */
    static boolean hasSeparateCondition(RequirementModel m) {
        return m.trigger() != null && m.conditions(ConditionKind.UNWANTED_CONDITION).stream()
                .noneMatch(c -> c.getSpan().start() >= m.trigger().getSpan().start()
                        && c.getSpan().end() <= m.trigger().getSpan().end())
                && !m.conditions(ConditionKind.UNWANTED_CONDITION).isEmpty();
    }

    /** Adds the When steps from trigger, unwanted conditions and action (FR-27). */
    static void whenEvent(RequirementModel m, ScenarioBuilder b, StepPhraser p) {
        if (m.trigger() != null) {
            b.when(p.event(m.trigger(), null), eventSources(m));
            if (hasSeparateCondition(m)) {
                for (ConditionNode condition : m.conditions(ConditionKind.UNWANTED_CONDITION)) {
                    b.when(EnglishGrammar.decapitalize(condition.getExpression()), condition);
                }
            }
        } else if (m.expectedBehaviors().isEmpty()) {
            ActionNode action = m.actions().get(0);
            b.when(p.event(null, action), action);
        } else {
            List<SyntaxNode> sources = new ArrayList<>(m.conditions(ConditionKind.STATE));
            sources.add(m.actions().get(0));
            b.when(p.relevantAction(m), sources.toArray(new SyntaxNode[0]));
        }
    }

    /** Returns the trigger together with the unwanted conditions from the same clause. */
    static SyntaxNode[] eventSources(RequirementModel m) {
        List<SyntaxNode> sources = new ArrayList<>();
        sources.add(m.trigger());
        if (!hasSeparateCondition(m)) {
            sources.addAll(m.conditions(ConditionKind.UNWANTED_CONDITION));
        }
        return sources.toArray(new SyntaxNode[0]);
    }

    /** Adds the Then steps from expected behaviors, constraints and outcome (FR-28). */
    static void thenExpected(RequirementModel m, ScenarioBuilder b, StepPhraser p) {
        List<ExpectedBehaviorNode> behaviors = m.expectedBehaviors();
        for (int i = 0; i < behaviors.size(); i++) {
            ExpectedBehaviorNode behavior = behaviors.get(i);
            b.then(p.outcome(m, behavior), behavior);
            int nextStart = i + 1 < behaviors.size() ? behaviors.get(i + 1).getSpan().start() : Integer.MAX_VALUE;
            for (ConditionNode constraint : m.conditions(ConditionKind.CONSTRAINT)) {
                int start = constraint.getSpan().start();
                if (start >= behavior.getSpan().end() && start < nextStart) {
                    b.then(p.constraint(constraint, m.actions().get(Math.min(i, m.actions().size() - 1))), constraint);
                }
            }
        }
        if (m.outcome() != null) {
            b.then(p.outcome(m.outcome()), m.outcome());
        }
    }

    /** Adds Then steps stating that the expected behavior or outcome does not occur. */
    static void thenNotExpected(RequirementModel m, ScenarioBuilder b, StepPhraser p) {
        for (ExpectedBehaviorNode behavior : m.expectedBehaviors()) {
            b.then(p.negate(p.outcome(m, behavior)), behavior);
        }
        if (m.outcome() != null) {
            b.then(p.negate(p.outcome(m.outcome())), m.outcome());
        }
    }

    /** Returns the title suffix that names the event or state. */
    static String circumstance(RequirementModel m, StepPhraser p) {
        if (m.trigger() != null) {
            String suffix = " when " + p.event(m.trigger(), null);
            return hasSeparateCondition(m) ? suffix + " and " + EnglishGrammar.decapitalize(
                    m.conditions(ConditionKind.UNWANTED_CONDITION).get(0).getExpression()) : suffix;
        }
        List<ConditionNode> conditions = contextConditions(m);
        if (conditions.isEmpty()) {
            return "";
        }
        return (conditions.get(0).getKind() == ConditionKind.STATE ? " while " : " when ") + p.context(conditions.get(0));
    }
}
