package edu.cse443.gherkingen.domain;

/**
 * Position of a syntax node in the requirement text.
 *
 * @param start index of the first character
 * @param end index after the last character
 */
public record TextSpan(int start, int end) {

    /** Checks the bounds. */
    public TextSpan {
        if (start < 0 || end < start) {
            throw new IllegalArgumentException("Invalid span " + start + ".." + end);
        }
    }

    /** Returns the part of {@code text} covered by this span. */
    public String in(String text) {
        return text.substring(Math.min(start, text.length()), Math.min(end, text.length()));
    }

    /** Returns whether the span covers no character. */
    public boolean isEmpty() {
        return start == end;
    }
}
