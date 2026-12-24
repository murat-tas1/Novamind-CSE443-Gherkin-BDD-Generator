package edu.cse443.gherkingen.domain;

/** Distinguishes defects of the requirement from failures of the system (FR-44). */
public enum ErrorClass {
    /** The requirement or input file is defective. */
    INPUT_ERROR("Input error"),
    /** The system failed while constructing scenarios. */
    GENERATION_ERROR("Generation error");

    private final String displayName;

    ErrorClass(String displayName) {
        this.displayName = displayName;
    }

    /** Returns the name shown to the user. */
    public String displayName() {
        return displayName;
    }
}
