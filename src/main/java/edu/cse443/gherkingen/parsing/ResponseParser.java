package edu.cse443.gherkingen.parsing;

import edu.cse443.gherkingen.domain.EnglishGrammar;
import edu.cse443.gherkingen.domain.TextSpan;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Splits phrases into parts while keeping their position in the requirement. */
final class ResponseParser {

    private static final Pattern JOINT = Pattern.compile(",?\\s+and\\s+(?:then\\s+)?|,\\s+(?:then\\s+)?",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern CONSTRAINT = Pattern.compile(
            ",?\\s+((?:for|within|in less than|in under|every|for at least|for up to|for at most|no later than|after)"
                    + "\\s+(?:an?|one|two|three|four|five|six|seven|eight|nine|ten|\\d+(?:[.,]\\d+)?)\\s*"
                    + "(?:business\\s+|working\\s+)?(?:milliseconds?|ms|seconds?|s|minutes?|min|hours?|h|days?|weeks?"
                    + "|months?|years?))$",
            Pattern.CASE_INSENSITIVE);

    /** A piece of text with its position. */
    record Part(String text, TextSpan span) {
    }

    private ResponseParser() {
    }

    /** Splits a response at "and" or commas where a new verb follows. */
    static List<Part> behaviors(String text, TextSpan span) {
        List<Part> result = new ArrayList<>();
        int from = 0;
        Matcher m = JOINT.matcher(text);
        while (m.find()) {
            if (startsWithAction(text.substring(m.end()))) {
                addPart(result, text, from, m.start(), span);
                from = m.end();
            }
        }
        addPart(result, text, from, text.length(), span);
        return result;
    }

    /** Splits a condition at "and" where both sides are complete clauses. */
    static List<Part> clauses(String text, TextSpan span) {
        Matcher m = Pattern.compile(",?\\s+and\\s+", Pattern.CASE_INSENSITIVE).matcher(text);
        int from = 0;
        List<Part> result = new ArrayList<>();
        while (m.find()) {
            String left = text.substring(from, m.start());
            String right = text.substring(m.end());
            boolean newSubject = EnglishGrammar.isDeterminer(right.split("\\s+")[0]);
            if (newSubject && EnglishGrammar.isClause(left) && EnglishGrammar.isClause(right)) {
                addPart(result, text, from, m.start(), span);
                from = m.end();
            }
        }
        addPart(result, text, from, text.length(), span);
        return result;
    }

    /** Finds a time constraint such as "for 15 minutes" at the end of a behavior, or returns {@code null}. */
    static Part constraint(Part behavior) {
        Matcher m = CONSTRAINT.matcher(behavior.text());
        return m.find() ? part(behavior.text(), m.start(1), m.end(1), behavior.span()) : null;
    }

    /** Returns {@code behavior} without the constraint at its end. */
    static Part withoutConstraint(Part behavior) {
        Matcher m = CONSTRAINT.matcher(behavior.text());
        return m.find() ? part(behavior.text(), 0, m.start(), behavior.span()) : behavior;
    }

    /** Returns whether the phrase starts with a verb, possibly after adverbs. */
    static boolean startsWithAction(String phrase) {
        String[] words = EnglishGrammar.split(phrase);
        int i = verbIndex(words);
        if (i >= words.length || !EnglishGrammar.isVerb(clean(words[i]))) {
            return false;
        }
        // "display the name and order number": a noun follows that is not introduced by an article.
        boolean last = i + 1 >= words.length;
        return i > 0 || !last || !NOUN_LIKE.contains(clean(words[i]).toLowerCase(Locale.ENGLISH));
    }

    private static final java.util.Set<String> NOUN_LIKE = java.util.Set.of("email", "order", "report", "record", "log",
            "file", "list", "view", "type", "rate", "group", "time", "test", "comment", "link", "input", "output",
            "schedule", "access", "control", "search", "request", "result", "review", "water", "light", "sound", "heat");

    /** Returns the index of the first word that is not an adverb. */
    static int verbIndex(String[] words) {
        int i = 0;
        while (i < words.length && EnglishGrammar.isAdverb(clean(words[i]))) {
            i++;
        }
        return i;
    }

    static String clean(String word) {
        return word.replaceAll("[^\\p{L}\\p{N}-]", "");
    }

    private static void addPart(List<Part> result, String text, int from, int to, TextSpan base) {
        if (from < to) {
            result.add(part(text, from, to, base));
        }
    }

    private static Part part(String text, int from, int to, TextSpan base) {
        return new Part(text.substring(from, to), new TextSpan(base.start() + from, base.start() + to));
    }
}
