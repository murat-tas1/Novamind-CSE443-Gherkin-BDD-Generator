package edu.cse443.gherkingen.domain;

/** The six EARS sentence patterns. */
public enum EarsPattern {
    /** {@code The <system> shall <response>.} */
    UBIQUITOUS("ubiquitous"),
    /** {@code When <trigger>, the <system> shall <response>.} */
    EVENT_DRIVEN("event-driven"),
    /** {@code While <state>, the <system> shall <response>.} */
    STATE_DRIVEN("state-driven"),
    /** {@code If <condition>, then the <system> shall <response>.} */
    UNWANTED_BEHAVIOR("unwanted behavior"),
    /** {@code Where <feature>, the <system> shall <response>.} */
    OPTIONAL_FEATURE("optional feature"),
    /** A combination of several clauses. */
    COMPLEX("complex");

    private final String displayName;

    EarsPattern(String displayName) {
        this.displayName = displayName;
    }

    /** Returns the name shown to the user. */
    public String displayName() {
        return displayName;
    }
}
