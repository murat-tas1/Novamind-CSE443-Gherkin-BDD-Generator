package edu.cse443.gherkingen.domain;

import java.util.Optional;

/** The user's format selection: automatic detection or one fixed format (FR-5). */
public final class FormatChoice {

    /** Let the system determine the format (FR-6). */
    public static final FormatChoice AUTO_DETECT = new FormatChoice(null);
    /** Always treat the text as EARS. */
    public static final FormatChoice EARS = new FormatChoice(RequirementFormat.EARS);
    /** Always treat the text as a user story. */
    public static final FormatChoice USER_STORY = new FormatChoice(RequirementFormat.USER_STORY);

    private final RequirementFormat format;

    private FormatChoice(RequirementFormat format) {
        this.format = format;
    }

    /** Returns the choice that selects {@code format}. */
    public static FormatChoice of(RequirementFormat format) {
        return new FormatChoice(format);
    }

    /** Returns the selected format, or empty for automatic detection. */
    public Optional<RequirementFormat> format() {
        return Optional.ofNullable(format);
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof FormatChoice && ((FormatChoice) o).format().equals(format());
    }

    @Override
    public int hashCode() {
        return format().hashCode();
    }

    @Override
    public String toString() {
        return format == null ? "Auto-detect" : format.displayName();
    }
}
