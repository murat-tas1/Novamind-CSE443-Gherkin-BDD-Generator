package edu.cse443.gherkingen.domain;

import java.time.Instant;

/** A requirement that has been submitted but not parsed yet, so only the user's format choice is known. */
public final class SubmittedRequirement extends Requirement {

    private final FormatChoice choice;

    /** Creates a requirement in the state {@link RequirementStatus#DRAFT}. */
    public SubmittedRequirement(String id, String rawText, FormatChoice choice, Instant submittedAt) {
        super(id, rawText, choice.format().orElse(null), submittedAt, RequirementStatus.DRAFT);
        this.choice = choice;
    }

    /** Returns the format selected by the user. */
    public FormatChoice getChoice() {
        return choice;
    }

    @Override
    public String describe() {
        return getFormat() == null ? "Unknown" : getFormat().displayName();
    }
}
