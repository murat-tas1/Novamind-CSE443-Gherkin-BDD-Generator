package edu.cse443.gherkingen.domain;

import java.util.Objects;

/** A structured, immutable error with everything the error report needs (FR-43). */
public abstract class ProcessingError extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final ErrorCode code;
    private final String stageName;
    private final String problematicInput;
    private final String suggestedAction;

    /** Creates an error. */
    protected ProcessingError(ErrorCode code, String stageName, String problematicInput, String reason,
            String suggestedAction, Throwable cause) {
        super(Objects.requireNonNull(reason), cause, false, false);
        this.code = Objects.requireNonNull(code);
        this.stageName = Objects.requireNonNull(stageName);
        this.problematicInput = Objects.requireNonNull(problematicInput);
        this.suggestedAction = Objects.requireNonNull(suggestedAction);
    }

    /** Returns the kind of error. */
    public ErrorCode code() {
        return code;
    }

    /** Returns the name of the processing stage. */
    public String stageName() {
        return stageName;
    }

    /** Returns the part of the input that caused the error. */
    public String problematicInput() {
        return problematicInput;
    }

    /** Returns the reason in plain English. */
    public String reason() {
        return getMessage();
    }

    /** Returns what the user can do. */
    public String suggestedAction() {
        return suggestedAction;
    }

    /** Returns whether this is only a warning. */
    public boolean isWarning() {
        return code.isWarning();
    }

    /** Returns the error class. */
    public abstract ErrorClass errorClass();
}
