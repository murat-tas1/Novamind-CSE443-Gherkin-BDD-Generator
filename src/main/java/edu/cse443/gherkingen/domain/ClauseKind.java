package edu.cse443.gherkingen.domain;

/** Kinds of clauses in an EARS sentence. */
public enum ClauseKind {
    /** {@code While <state>}. */
    WHILE("While"),
    /** {@code Where <feature>}. */
    WHERE("Where"),
    /** {@code When <trigger>}. */
    WHEN("When"),
    /** {@code If <condition>, then}. */
    IF("If"),
    /** The name of the system, between the conditions and "shall". */
    SYSTEM("the"),
    /** The response after "shall". */
    RESPONSE("shall");

    private final String keyword;

    ClauseKind(String keyword) {
        this.keyword = keyword;
    }

    /** Returns the word that introduces the clause. */
    public String keyword() {
        return keyword;
    }
}
