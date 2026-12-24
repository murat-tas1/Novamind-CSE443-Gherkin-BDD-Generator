package edu.cse443.gherkingen.domain;

import java.util.EnumSet;
import java.util.Set;

/** Life cycle of a requirement, following the state machine diagram of the RAD (Figure 7). */
public enum RequirementStatus {
    /** Being written or edited. */
    DRAFT,
    /** Handed to the processing pipeline. */
    SUBMITTED,
    /** Syntax and structure are valid. */
    VALIDATED,
    /** Adapted, and the syntax tree is built. */
    MODELED,
    /** Scenarios exist. */
    GENERATED,
    /** Stopped by an input error. */
    REJECTED,
    /** Stopped by a generation error. */
    FAILED,
    /** The feature was written to a file. */
    EXPORTED;

    /** Returns whether the state machine allows moving from this state to {@code next}. */
    public boolean canChangeTo(RequirementStatus next) {
        return successors().contains(next);
    }

    private Set<RequirementStatus> successors() {
        switch (this) {
            case DRAFT:
                return EnumSet.of(SUBMITTED);
            case SUBMITTED:
                return EnumSet.of(VALIDATED, REJECTED, FAILED);
            case VALIDATED:
                return EnumSet.of(MODELED, FAILED);
            case MODELED:
                return EnumSet.of(GENERATED, FAILED);
            case GENERATED:
                return EnumSet.of(EXPORTED, DRAFT);
            case EXPORTED:
                return EnumSet.of(EXPORTED, DRAFT);
            default:
                return EnumSet.of(DRAFT);
        }
    }
}
