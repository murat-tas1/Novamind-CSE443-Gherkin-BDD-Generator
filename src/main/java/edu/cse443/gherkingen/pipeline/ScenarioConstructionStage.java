package edu.cse443.gherkingen.pipeline;

import edu.cse443.gherkingen.domain.RequirementStatus;
import edu.cse443.gherkingen.generation.ScenarioGenerator;

/** Stage 5: generates the feature with its scenarios (FR-25). */
public final class ScenarioConstructionStage extends ProcessingStage {

    private final ScenarioGenerator generator;

    /** Creates the stage. */
    public ScenarioConstructionStage(ScenarioGenerator generator) {
        super("Scenario Construction");
        this.generator = generator;
    }

    @Override
    protected boolean process(ProcessingContext ctx) {
        ctx.setFeature(generator.generate(ctx.getModel(), ctx.getOptions()));
        ctx.getRequirement().transitionTo(RequirementStatus.GENERATED);
        return true;
    }
}
