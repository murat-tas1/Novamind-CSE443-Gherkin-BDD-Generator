package edu.cse443.gherkingen.domain;

import java.util.Objects;

/**
 * A supported input format together with a description of its syntax.
 *
 * <p>This is a value class with constants instead of a Java {@code enum}, so a third format can be
 * introduced without editing this file (NFR-13, objective O-5).
 */
public final class RequirementFormat {

    /** Easy Approach to Requirements Syntax. */
    public static final RequirementFormat EARS = new RequirementFormat("EARS", "EARS",
            "[While <state>,] [Where <feature>,] [When <trigger>,] [If <condition>, then] the <system> shall <response>.");
    /** The user story template. */
    public static final RequirementFormat USER_STORY = new RequirementFormat("USER_STORY", "User Story",
            "As a <role>, I want <capability>, so that <benefit>.");

    private final String name;
    private final String displayName;
    private final String syntaxDescription;

    /**
     * Creates a format.
     *
     * @param name unique technical name, also used in the database
     * @param displayName name shown to the user
     * @param syntaxDescription template of the format
     */
    public RequirementFormat(String name, String displayName, String syntaxDescription) {
        this.name = Objects.requireNonNull(name);
        this.displayName = Objects.requireNonNull(displayName);
        this.syntaxDescription = Objects.requireNonNull(syntaxDescription);
    }

    /** Returns the unique technical name. */
    public String name() {
        return name;
    }

    /** Returns the name shown to the user. */
    public String displayName() {
        return displayName;
    }

    /** Returns the template of the format. */
    public String syntaxDescription() {
        return syntaxDescription;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof RequirementFormat && ((RequirementFormat) o).name.equals(name);
    }

    @Override
    public int hashCode() {
        return name.hashCode();
    }

    @Override
    public String toString() {
        return displayName;
    }
}
