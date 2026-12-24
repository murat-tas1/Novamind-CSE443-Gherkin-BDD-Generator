package edu.cse443.gherkingen.pipeline;

import edu.cse443.gherkingen.domain.RequirementStatus;
import edu.cse443.gherkingen.parsing.SyntaxTreeFactory;

/** Stage 4: builds the requirement syntax tree (FR-14, FR-15). */
public final class SyntaxTreeConstructionStage extends ProcessingStage {

    private final SyntaxTreeFactory treeFactory;

    /** Creates the stage. */
    public SyntaxTreeConstructionStage(SyntaxTreeFactory treeFactory) {
        super("Syntax Tree Construction");
        this.treeFactory = treeFactory;
    }

    @Override
    protected boolean process(ProcessingContext ctx) {
        ctx.setModel(ctx.getModel().withRoot(treeFactory.build(ctx.getModel())));
        ctx.getRequirement().transitionTo(RequirementStatus.MODELED);
        return true;
    }
}
