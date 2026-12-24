package edu.cse443.gherkingen.generation;

import edu.cse443.gherkingen.domain.GherkinScenario;
import edu.cse443.gherkingen.domain.RequirementModel;
import edu.cse443.gherkingen.domain.ScenarioType;
import java.util.List;

/** The user supplies invalid data (FR-31). */
public final class InvalidInputFlowStrategy extends AbstractFlowStrategy {

    /** Creates the strategy. */
    public InvalidInputFlowStrategy() {
        super(ScenarioType.INVALID_INPUT);
    }

    @Override
    public boolean appliesTo(RequirementModel model) {
        return SuppliedInput.find(model).isPresent();
    }

    @Override
    public List<GherkinScenario> buildScenarios(RequirementModel m, ScenarioBuilder b, StepPhraser p) {
        SuppliedInput input = SuppliedInput.find(m).orElseThrow();
        b.reset().type(type()).title(input.operation(p) + " is rejected for " + input.phrase().invalidSummary());
        givenContext(m, b, p);
        b.when(input.withData(false), input.source());
        thenNotExpected(m, b, p);
        if (m.outcome() == null) {
            b.then(input.subject() + " should be informed that the input is invalid", input.source());
        }
        return List.of(b.build());
    }
}
