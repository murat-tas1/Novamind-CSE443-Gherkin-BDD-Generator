package edu.cse443.gherkingen.domain;

/** A defect in the requirement or file provided by the user. */
public final class InputError extends ProcessingError {

    private static final long serialVersionUID = 1L;

    /** Creates an input error. */
    public InputError(ErrorCode code, String stageName, String problematicInput, String reason,
            String suggestedAction) {
        super(code, stageName, problematicInput, reason, suggestedAction, null);
    }

    @Override
    public ErrorClass errorClass() {
        return ErrorClass.INPUT_ERROR;
    }
}
