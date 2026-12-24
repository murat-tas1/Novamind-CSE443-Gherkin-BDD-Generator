package edu.cse443.gherkingen.parsing;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Splits requirement text into tokens with positions (FR-9). */
public final class Tokenizer {

    private static final Pattern TOKEN = Pattern.compile(
            "\"[^\"]*\"|\\d+(?:[.,]\\d+)*|[\\p{L}\\p{N}_]+(?:[-'’./@][\\p{L}\\p{N}_]+)*|[^\\s]");
    private static final Set<String> KEYWORDS =
            Set.of("while", "when", "where", "if", "then", "shall", "as", "want", "so", "that");

    /** Returns the tokens of {@code text} in order. */
    public List<Token> tokenize(String text) {
        List<Token> tokens = new ArrayList<>();
        Matcher m = TOKEN.matcher(text);
        while (m.find()) {
            tokens.add(new Token(m.group(), kindOf(m.group()), m.start(), m.end()));
        }
        return List.copyOf(tokens);
    }

    private TokenKind kindOf(String token) {
        char c = token.charAt(0);
        if (KEYWORDS.contains(token.toLowerCase(Locale.ENGLISH))) {
            return TokenKind.KEYWORD;
        }
        if (Character.isDigit(c)) {
            return TokenKind.NUMBER;
        }
        return Character.isLetter(c) || token.length() > 1 ? TokenKind.WORD : TokenKind.SYMBOL;
    }
}
