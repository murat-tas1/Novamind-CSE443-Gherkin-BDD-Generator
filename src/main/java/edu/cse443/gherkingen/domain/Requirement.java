package edu.cse443.gherkingen.domain;

import java.time.Instant;
import java.util.Objects;

/** A statement of required behavior submitted by the user. */
public abstract class Requirement {

    private final String id;
    private final String rawText;
    private final RequirementFormat format;
    private final Instant submittedAt;
    private volatile RequirementStatus status;

    /**
     * Creates a requirement.
     *
     * @param format the format, or {@code null} while it is unknown
     */
    protected Requirement(String id, String rawText, RequirementFormat format, Instant submittedAt,
            RequirementStatus status) {
        this.id = Objects.requireNonNull(id);
        this.rawText = Objects.requireNonNull(rawText);
        this.format = format;
        this.submittedAt = Objects.requireNonNull(submittedAt);
        this.status = Objects.requireNonNull(status);
    }

    /** Returns the unique identifier, for example {@code REQ-0007}. */
    public String getId() {
        return id;
    }

    /** Returns the text exactly as the user entered it. */
    public String getRawText() {
        return rawText;
    }

    /** Returns the format, or {@code null} while it is unknown. */
    public RequirementFormat getFormat() {
        return format;
    }

    /** Returns the time of submission. */
    public Instant getSubmittedAt() {
        return submittedAt;
    }

    /** Returns the current life-cycle state. */
    public RequirementStatus getStatus() {
        return status;
    }

    /** Returns a short description of the kind of requirement, such as "EARS, unwanted behavior". */
    public abstract String describe();

    /**
     * Moves the requirement to another state.
     *
     * @throws IllegalStateException if the state machine has no such transition
     */
    public void transitionTo(RequirementStatus next) {
        if (!status.canChangeTo(next)) {
            throw new IllegalStateException("A requirement cannot go from " + status + " to " + next);
        }
        status = next;
    }
}
