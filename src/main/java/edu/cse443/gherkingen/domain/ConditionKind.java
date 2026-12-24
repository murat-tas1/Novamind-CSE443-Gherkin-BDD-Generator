package edu.cse443.gherkingen.domain;

/** Kinds of conditions in a requirement. */
public enum ConditionKind {
    /** Must hold before the behavior starts. */
    PRECONDITION,
    /** A continuing state (EARS "While"). */
    STATE,
    /** Limits the response, for example "for 15 minutes". */
    CONSTRAINT,
    /** An undesired situation (EARS "If"). */
    UNWANTED_CONDITION,
    /** An optional feature (EARS "Where"). */
    FEATURE_OPTION
}
