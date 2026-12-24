package edu.cse443.gherkingen.generation;

import edu.cse443.gherkingen.domain.ActionNode;
import edu.cse443.gherkingen.domain.ConditionKind;
import edu.cse443.gherkingen.domain.GherkinScenario;
import edu.cse443.gherkingen.domain.RequirementModel;
import edu.cse443.gherkingen.domain.ScenarioType;
import java.util.List;
import java.util.Optional;

/** The normal, successful flow (FR-25). Unwanted behavior has its own strategy. */
public final class NormalFlowStrategy extends AbstractFlowStrategy {

    /** Creates the strategy. */
    public NormalFlowStrategy() {
        super(ScenarioType.NORMAL);
    }

    @Override
    public boolean appliesTo(RequirementModel model) {
        return model.conditions(ConditionKind.UNWANTED_CONDITION).isEmpty();
    }

    @Override
    public List<GherkinScenario> buildScenarios(RequirementModel m, ScenarioBuilder b, StepPhraser p) {
        boolean userAction = m.expectedBehaviors().isEmpty();
        Optional<NumericLimit> count = m.trigger() == null ? Optional.empty()
                : NumericLimit.inCondition(p.event(m.trigger(), null)).filter(NumericLimit::isCount);
        if (count.isPresent()) {
            // The scenario below the limit belongs to the boundary flow, which can be switched off.
            return RepeatedEvent.scenarios(m, b, p, count.get()).subList(0, 1);
        }
        b.reset().type(ScenarioType.NORMAL)
                .title(userAction ? p.successTitle(m) : p.responseTitle(m, false) + circumstance(m, p));
        givenContext(m, b, p);
        if (userAction) {
            ActionNode action = m.actions().get(0);
            b.when(SuppliedInput.find(m).map(i -> i.withData(true)).orElse(p.event(null, action)), action);
        } else {
            whenEvent(m, b, p);
        }
        thenExpected(m, b, p);
        return List.of(b.build());
    }
}
