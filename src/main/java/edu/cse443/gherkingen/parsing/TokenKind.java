package edu.cse443.gherkingen.parsing;

/** Kinds of tokens. */
public enum TokenKind {
    /** A word that has a meaning in a requirement format, such as "when" or "shall". */
    KEYWORD,
    /** Any other word. */
    WORD,
    /** A number. */
    NUMBER,
    /** Punctuation. */
    SYMBOL
}
