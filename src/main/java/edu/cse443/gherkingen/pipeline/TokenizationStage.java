package edu.cse443.gherkingen.pipeline;

import edu.cse443.gherkingen.parsing.Tokenizer;

/** Stage 2: splits the requirement into tokens (FR-9). */
public final class TokenizationStage extends ProcessingStage {

    private final Tokenizer tokenizer;

    /** Creates the stage. */
    public TokenizationStage(Tokenizer tokenizer) {
        super("Tokenization");
        this.tokenizer = tokenizer;
    }

    @Override
    protected boolean process(ProcessingContext ctx) {
        ctx.setTokens(tokenizer.tokenize(ctx.getRequirement().getRawText()));
        return true;
    }
}
