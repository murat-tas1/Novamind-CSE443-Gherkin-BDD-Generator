package edu.cse443.gherkingen.domain;

/** A failure of the system while constructing or checking scenarios. */
public final class GenerationError extends ProcessingError {

    private static final long serialVersionUID = 1L;

    /** Creates a generation error; {@code cause} may be {@code null}. */
    public GenerationError(ErrorCode code, String stageName, String problematicInput, String reason,
            String suggestedAction, Throwable cause) {
        super(code, stageName, problematicInput, reason, suggestedAction, cause);
    }

    @Override
    public ErrorClass errorClass() {
        return ErrorClass.GENERATION_ERROR;
    }
}
