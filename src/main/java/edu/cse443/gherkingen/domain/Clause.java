package edu.cse443.gherkingen.domain;

/**
 * One clause of an EARS sentence.
 *
 * @param kind kind of the clause
 * @param text text without the keyword
 * @param span position of {@code text} in the requirement
 */
public record Clause(ClauseKind kind, String text, TextSpan span) {
}
