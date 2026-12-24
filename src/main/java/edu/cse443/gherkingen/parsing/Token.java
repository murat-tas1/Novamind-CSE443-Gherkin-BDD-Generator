package edu.cse443.gherkingen.parsing;

/**
 * A word or symbol of a requirement with its position.
 *
 * @param text the characters
 * @param kind the kind
 * @param start index of the first character
 * @param end index after the last character
 */
public record Token(String text, TokenKind kind, int start, int end) {

    /** Returns whether the token is {@code word}, ignoring case. */
    public boolean is(String word) {
        return text.equalsIgnoreCase(word);
    }
}
