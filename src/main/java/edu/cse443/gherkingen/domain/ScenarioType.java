package edu.cse443.gherkingen.domain;

/** Types of generated scenarios. All except {@link #NORMAL} are alternative flows. */
public enum ScenarioType {
    /** The normal, successful path. */
    NORMAL("Normal"),
    /** Wrong data is supplied. */
    INVALID_INPUT("Invalid input"),
    /** Required data is not supplied. */
    MISSING_INFORMATION("Missing information"),
    /** The actor lacks the required permission or state. */
    UNAUTHORIZED("Unauthorized"),
    /** A value at or next to a limit. */
    BOUNDARY("Boundary"),
    /** The operation fails, or an unwanted condition does not occur. */
    EXCEPTIONAL("Exceptional");

    private final String displayName;

    ScenarioType(String displayName) {
        this.displayName = displayName;
    }

    /** Returns the name shown to the user. */
    public String displayName() {
        return displayName;
    }
}
