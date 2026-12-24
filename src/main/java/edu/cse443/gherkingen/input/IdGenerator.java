package edu.cse443.gherkingen.input;

/** Creates consecutive requirement identifiers such as {@code REQ-0007}. */
public final class IdGenerator {

    private static final String PREFIX = "REQ-";

    private int next;

    /** Creates a generator that starts at {@code REQ-0001}. */
    public IdGenerator() {
        this(1);
    }

    /** Creates a generator that starts at {@code first}, for example after the highest stored number. */
    public IdGenerator(int first) {
        this.next = Math.max(1, first);
    }

    /** Returns the next unused identifier. */
    public synchronized String nextRequirementId() {
        return String.format("%s%04d", PREFIX, next++);
    }

    /** Skips all numbers up to {@code used}, which are already stored in the history. */
    public synchronized void continueAfter(int used) {
        next = Math.max(next, used + 1);
    }
}
