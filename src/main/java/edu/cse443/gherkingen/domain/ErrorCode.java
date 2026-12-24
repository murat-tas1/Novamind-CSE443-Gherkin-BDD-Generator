package edu.cse443.gherkingen.domain;

/** Kinds of errors with the title shown in the error report. */
public enum ErrorCode {
    /** No text was entered (FR-8). */
    EMPTY_REQUIREMENT("Empty requirement"),
    /** The text is longer than allowed. */
    REQUIREMENT_TOO_LONG("Requirement too long"),
    /** The import file cannot be used. */
    UNREADABLE_FILE("Unreadable file"),
    /** The text matches no installed format. */
    UNSUPPORTED_FORMAT("Unsupported format"),
    /** The text violates the syntax of its format (FR-19). */
    SYNTAX_ERROR("Syntax error"),
    /** No actor (FR-20). */
    MISSING_ACTOR("Missing actor"),
    /** No action (FR-21). */
    MISSING_ACTION("Missing action"),
    /** No expected behavior (FR-22). */
    INCOMPLETE_EXPECTED_BEHAVIOR("Incomplete expected behavior"),
    /** Contradictory elements (FR-23); a warning that does not stop processing. */
    CONSISTENCY_WARNING("Consistency warning"),
    /** A scenario without When or Then (FR-34). */
    INCOMPLETE_SCENARIO("Incomplete scenario"),
    /** The output is not valid Gherkin. */
    INVALID_OUTPUT("Invalid Gherkin output"),
    /** An unexpected fault (FR-45). */
    INTERNAL_FAULT("Internal generation error");

    private final String title;

    ErrorCode(String title) {
        this.title = title;
    }

    /** Returns the title shown to the user. */
    public String title() {
        return title;
    }

    /** Returns whether processing continues after this finding. */
    public boolean isWarning() {
        return this == CONSISTENCY_WARNING;
    }
}
