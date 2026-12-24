package edu.cse443.gherkingen.generation;

import edu.cse443.gherkingen.domain.GherkinScenario;
import edu.cse443.gherkingen.domain.RequirementModel;
import edu.cse443.gherkingen.domain.ScenarioType;
import java.util.List;

/** The user leaves out required data (FR-31). */
public final class MissingInformationFlowStrategy extends AbstractFlowStrategy {

    /** Creates the strategy. */
    public MissingInformationFlowStrategy() {
        super(ScenarioType.MISSING_INFORMATION);
    }

    @Override
    public boolean appliesTo(RequirementModel model) {
        return SuppliedInput.find(model).isPresent();
    }

    @Override
    public List<GherkinScenario> buildScenarios(RequirementModel m, ScenarioBuilder b, StepPhraser p) {
        SuppliedInput input = SuppliedInput.find(m).orElseThrow();
        String item = "the " + input.phrase().mainItem() + " " + input.phrase().verbForMainItem();
        b.reset().type(type()).title(input.operation(p) + " is rejected when " + item + " missing");
        givenContext(m, b, p);
        b.when(input.withoutMainItem(), input.source());
        b.then(input.subject() + " should be informed that " + item + " required", input.source());
        return List.of(b.build());
    }
}
