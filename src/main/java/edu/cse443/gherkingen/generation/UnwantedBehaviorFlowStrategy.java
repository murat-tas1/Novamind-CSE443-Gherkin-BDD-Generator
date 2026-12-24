package edu.cse443.gherkingen.generation;

import edu.cse443.gherkingen.domain.ConditionKind;
import edu.cse443.gherkingen.domain.ConditionNode;
import edu.cse443.gherkingen.domain.EnglishGrammar;
import edu.cse443.gherkingen.domain.GherkinScenario;
import edu.cse443.gherkingen.domain.RequirementModel;
import edu.cse443.gherkingen.domain.ScenarioType;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Builds one scenario in which the unwanted condition occurs and one in which it does not (FR-30). The
 * strategy belongs to the normal flow and therefore cannot be switched off.
 */
public final class UnwantedBehaviorFlowStrategy extends AbstractFlowStrategy {

    /** Creates the strategy. */
    public UnwantedBehaviorFlowStrategy() {
        super(ScenarioType.NORMAL);
    }

    @Override
    public boolean appliesTo(RequirementModel model) {
        return !model.conditions(ConditionKind.UNWANTED_CONDITION).isEmpty();
    }

    @Override
    public List<GherkinScenario> buildScenarios(RequirementModel m, ScenarioBuilder b, StepPhraser p) {
        Optional<NumericLimit> count = hasSeparateCondition(m) ? Optional.empty()
                : NumericLimit.inCondition(p.event(m.trigger(), null)).filter(NumericLimit::isCount);
        if (count.isPresent()) {
            return RepeatedEvent.scenarios(m, b, p, count.get());
        }
        List<GherkinScenario> result = new ArrayList<>();
        b.reset().type(ScenarioType.NORMAL).title(p.responseTitle(m, false) + circumstance(m, p));
        givenContext(m, b, p);
        whenEvent(m, b, p);
        thenExpected(m, b, p);
        result.add(b.build());
        result.add(conditionDoesNotOccur(m, b, p));
        return result;
    }

    private GherkinScenario conditionDoesNotOccur(RequirementModel m, ScenarioBuilder b, StepPhraser p) {
        // If the clause joins several conditions, it is enough that the first one does not occur.
        ConditionNode condition = m.conditions(ConditionKind.UNWANTED_CONDITION).get(0);
        String negated = p.negate(EnglishGrammar.decapitalize(condition.getExpression()));
        b.reset().type(ScenarioType.EXCEPTIONAL).title(p.responseTitle(m, true) + " when " + negated);
        givenContext(m, b, p);
        if (hasSeparateCondition(m)) {
            b.when(p.event(m.trigger(), null), m.trigger());
        }
        b.when(negated, condition);
        thenNotExpected(m, b, p);
        return b.build();
    }
}
