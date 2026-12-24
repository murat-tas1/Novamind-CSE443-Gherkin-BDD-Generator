package edu.cse443.gherkingen.parsing;

import edu.cse443.gherkingen.domain.ClauseKind;
import edu.cse443.gherkingen.domain.EarsPattern;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Finds the clauses of an EARS sentence and identifies its pattern (FR-10). */
public final class EarsPatternMatcher {

    private static final Set<ClauseKind> CONDITIONS =
            Set.of(ClauseKind.WHILE, ClauseKind.WHERE, ClauseKind.WHEN, ClauseKind.IF);

    /** A clause as a list of tokens, without its keyword and surrounding punctuation. */
    record Segment(ClauseKind kind, List<Token> tokens) {
    }

    /** Returns the pattern of the sentence. */
    public EarsPattern match(List<Token> tokens) {
        List<ClauseKind> kinds = new ArrayList<>();
        for (Segment segment : segments(tokens)) {
            if (CONDITIONS.contains(segment.kind()) && !kinds.contains(segment.kind())) {
                kinds.add(segment.kind());
            }
        }
        if (kinds.isEmpty()) {
            return EarsPattern.UBIQUITOUS;
        }
        if (kinds.size() > 1) {
            return EarsPattern.COMPLEX;
        }
        switch (kinds.get(0)) {
            case WHILE:
                return EarsPattern.STATE_DRIVEN;
            case WHERE:
                return EarsPattern.OPTIONAL_FEATURE;
            case WHEN:
                return EarsPattern.EVENT_DRIVEN;
            default:
                return EarsPattern.UNWANTED_BEHAVIOR;
        }
    }

    /** Returns the tokens of each kind of clause. */
    public Map<ClauseKind, List<Token>> clauses(List<Token> tokens) {
        Map<ClauseKind, List<Token>> result = new EnumMap<>(ClauseKind.class);
        for (Segment segment : segments(tokens)) {
            result.computeIfAbsent(segment.kind(), k -> new ArrayList<>()).addAll(segment.tokens());
        }
        return result;
    }

    /** Returns the clauses in sentence order. */
    List<Segment> segments(List<Token> tokens) {
        List<Segment> result = new ArrayList<>();
        int shall = indexOf(tokens, "shall", 0);
        int end = shall < 0 ? tokens.size() : shall;
        int i = 0;
        while (i < end) {
            ClauseKind kind = conditionKind(tokens.get(i));
            if (kind == null) {
                break;
            }
            int stop = endOfCondition(tokens, i + 1, end);
            addSegment(result, kind, tokens.subList(i + 1, stop));
            i = stop;
            while (i < end && (tokens.get(i).is(",") || tokens.get(i).is("then")
                    || tokens.get(i).is("and") && i + 1 < end && conditionKind(tokens.get(i + 1)) != null)) {
                i++;
            }
        }
        addSegment(result, ClauseKind.SYSTEM, tokens.subList(i, end));
        if (shall >= 0) {
            addSegment(result, ClauseKind.RESPONSE, tokens.subList(shall + 1, tokens.size()));
        }
        return result;
    }

    /**
     * Finds where a condition ends: at the comma or "then" after which either another condition or the
     * system name follows. Commas inside lists ("a, b and c") are skipped.
     */
    private int endOfCondition(List<Token> tokens, int from, int end) {
        int candidate = -1;
        for (int i = from; i < end; i++) {
            if (i > from && tokens.get(i).is("then")) {
                return i;
            }
            if (tokens.get(i).is(",")) {
                int next = i + 1;
                if (next < end && tokens.get(next).is("and")) {
                    next++;
                }
                if (next < end && (conditionKind(tokens.get(next)) != null || tokens.get(next).is("then"))) {
                    return i;
                }
                candidate = i;
            }
        }
        return candidate < 0 ? end : candidate;
    }

    /** Returns the kind of condition introduced by {@code token}, or {@code null}. */
    static ClauseKind conditionKind(Token token) {
        for (ClauseKind kind : CONDITIONS) {
            if (token.is(kind.keyword())) {
                return kind;
            }
        }
        return null;
    }

    static int indexOf(List<Token> tokens, String word, int from) {
        for (int i = from; i < tokens.size(); i++) {
            if (tokens.get(i).is(word)) {
                return i;
            }
        }
        return -1;
    }

    private void addSegment(List<Segment> result, ClauseKind kind, List<Token> tokens) {
        int from = 0;
        int to = tokens.size();
        while (from < to && tokens.get(from).is(",")) {
            from++;
        }
        while (to > from && isTrailingPunctuation(tokens.get(to - 1))) {
            to--;
        }
        result.add(new Segment(kind, List.copyOf(tokens.subList(from, to))));
    }

    private boolean isTrailingPunctuation(Token token) {
        return token.is(".") || token.is(",") || token.is(";") || token.is("!") || token.is(":");
    }
}
