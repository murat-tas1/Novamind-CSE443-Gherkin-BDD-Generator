package edu.cse443.gherkingen.generation;

import edu.cse443.gherkingen.domain.EnglishGrammar;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** A numeric limit found in a phrase, such as "three times", "exceeds 10 MB" or "at least 8 characters". */
final class NumericLimit {

    /** Relation between a value and the limit. */
    enum Relation {
        /** value &gt; limit. */
        ABOVE,
        /** value &gt;= limit. */
        AT_LEAST,
        /** value &lt; limit. */
        BELOW,
        /** value &lt;= limit. */
        AT_MOST
    }

    private static final List<String> WORDS = List.of("zero", "one", "two", "three", "four", "five", "six", "seven",
            "eight", "nine", "ten", "eleven", "twelve");
    private static final String NUMBER = "(\\d+(?:\\.\\d+)?|one|two|three|four|five|six|seven|eight|nine|ten|eleven"
            + "|twelve)\\b";
    private static final String MORE = "(?:more|greater|higher|larger|longer|older|bigger|heavier|warmer|hotter|later)";
    private static final String LESS = "(?:less|fewer|lower|smaller|shorter|younger|lighter|colder|earlier)";

    private record Form(Pattern pattern, Relation relation, String replacement) {
    }

    /** Ordered from specific to general; group 1 is always the number. */
    private static final List<Form> FORMS = List.of(
            form("(?:does|do) not exceed\\s+", Relation.AT_MOST, "is exactly"),
            form("(?:is|are) not " + MORE + " than\\s+", Relation.AT_MOST, "is exactly"),
            form("(?:is|are) not " + LESS + " than\\s+", Relation.AT_LEAST, "is exactly"),
            form("(?:exceeds?|(?:rises?|goes|climbs?) above)\\s+", Relation.ABOVE, "is exactly"),
            form("(?:reach(?:es)?)\\s+", Relation.AT_LEAST, "is exactly"),
            form("(?:drops?|falls?|goes) below\\s+", Relation.BELOW, "is exactly"),
            form("(?:no|not) " + MORE + " than\\s+", Relation.AT_MOST, "exactly"),
            form("(?:no|not) " + LESS + " than\\s+", Relation.AT_LEAST, "exactly"),
            form("(?:" + MORE + " than|over|above)\\s+", Relation.ABOVE, "exactly"),
            form("(?:" + LESS + " than|below|under)\\s+", Relation.BELOW, "exactly"),
            form("(?:at least|a minimum of)\\s+", Relation.AT_LEAST, "exactly"),
            form("(?:at most|up to|a maximum of|limited to)\\s+", Relation.AT_MOST, "exactly"));
    private static final Pattern COUNT = Pattern.compile("\\b(?:" + NUMBER
            + "\\s+(?:(?:consecutive|successive)\\s+)?times(?:\\s+in a row)?|(twice))\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern BARE = Pattern.compile("(?<!within |in |every |of |last |next |status |code |error )\\b"
            + NUMBER + "(?=\\s*(?:%|°|\\p{L}+(?:s|MB|KB|GB|TB|kg|cm|km|mm|ms)\\b"
            + "|(?:second|minute|hour|day|week|month|year)\\b|(?:consecutive|successive|failed|invalid|unsuccessful)\\s))", Pattern.CASE_INSENSITIVE);

    private final String text;
    private final int start;
    private final int end;
    private final BigDecimal value;
    private final boolean spelledOut;
    private final Relation relation;
    private final String replacement;
    private final boolean count;

    private NumericLimit(String text, int start, int end, String number, Relation relation, String replacement,
            boolean count) {
        this.text = text;
        this.start = start;
        this.end = end;
        int word = WORDS.indexOf(number.toLowerCase(Locale.ENGLISH));
        this.spelledOut = word >= 0;
        this.value = spelledOut ? BigDecimal.valueOf(word) : new BigDecimal(number);
        this.relation = relation;
        this.replacement = replacement;
        this.count = count;
    }

    private static Form form(String prefix, Relation relation, String replacement) {
        return new Form(Pattern.compile("\\b" + prefix + NUMBER, Pattern.CASE_INSENSITIVE), relation, replacement);
    }

    /** Finds a limit in a condition or event; a number without comparison means "at least". */
    static Optional<NumericLimit> inCondition(String text) {
        Matcher times = COUNT.matcher(text);
        if (times.find()) {
            return Optional.of(countLimit(text, times));
        }
        Optional<NumericLimit> explicit = explicit(text);
        if (explicit.isPresent()) {
            return explicit;
        }
        Matcher orMore = Pattern.compile("\\b" + NUMBER + "((?:\\s+\\S+)?)\\s+or (more|fewer|less|above|below)\\b",
                Pattern.CASE_INSENSITIVE).matcher(text);
        if (orMore.find()) {
            boolean up = orMore.group(3).matches("(?i)more|above");
            String shortened = text.substring(0, orMore.end(2)) + text.substring(orMore.end());
            return Optional.of(new NumericLimit(shortened, orMore.start(), orMore.end(1), orMore.group(1),
                    up ? Relation.AT_LEAST : Relation.AT_MOST, "exactly", false));
        }
        Matcher bare = BARE.matcher(text);
        return bare.find() ? Optional.of(new NumericLimit(text, bare.start(), bare.end(1), bare.group(1),
                Relation.AT_LEAST, "exactly", false)) : Optional.empty();
    }

    /** Finds a limit that is stated with a comparison such as "at most". */
    static Optional<NumericLimit> explicit(String text) {
        for (Form form : FORMS) {
            Matcher m = form.pattern().matcher(text);
            if (m.find()) {
                String before = text.substring(0, m.start()).stripTrailing();
                String replacement = form.replacement().startsWith("is") && EnglishGrammar.isPlural(before)
                        ? "are exactly" : form.replacement();
                return Optional.of(new NumericLimit(text, m.start(), m.end(1), m.group(1), form.relation(),
                        replacement, false));
            }
        }
        return Optional.empty();
    }

    /** Finds every limit in a response, for example both ends of "at least 8 and at most 20 characters". */
    static List<NumericLimit> inResponse(String text) {
        List<NumericLimit> result = new ArrayList<>();
        Matcher range = Pattern.compile("\\bbetween\\s+" + NUMBER + "\\s+and\\s+" + NUMBER,
                Pattern.CASE_INSENSITIVE).matcher(text);
        if (range.find()) {
            result.add(new NumericLimit(text, range.start(), range.end(1), range.group(1), Relation.AT_LEAST,
                    "exactly", false));
            result.add(new NumericLimit(text, range.start(), range.end(2), range.group(2), Relation.AT_MOST,
                    "exactly", false));
            return result;
        }
        for (Form form : FORMS) {
            Matcher m = form.pattern().matcher(text);
            while (m.find()) {
                boolean covered = result.stream().anyMatch(l -> m.start() < l.end && m.end() > l.start);
                if (!covered) {
                    result.add(new NumericLimit(text, m.start(), m.end(1), m.group(1), form.relation(),
                            form.replacement(), false));
                }
            }
        }
        result.sort(Comparator.comparingInt(l -> l.start));
        return result;
    }

    private static NumericLimit countLimit(String text, Matcher times) {
        String number = times.group(2) != null ? "two" : times.group(1);
        int start = times.start();
        Matcher prefix = Pattern.compile("(?:(more than|over)|at least)\\s+$", Pattern.CASE_INSENSITIVE)
                .matcher(text.substring(0, start));
        if (prefix.find()) {
            start = prefix.start();
            if (prefix.group(1) != null) {
                int n = WORDS.contains(number.toLowerCase(Locale.ENGLISH))
                        ? WORDS.indexOf(number.toLowerCase(Locale.ENGLISH)) : new BigDecimal(number).intValue();
                number = WORDS.contains(number.toLowerCase(Locale.ENGLISH)) && n + 1 < WORDS.size()
                        ? WORDS.get(n + 1) : String.valueOf(n + 1);
            }
        }
        return new NumericLimit(text, start, times.end(), number, Relation.AT_LEAST, "", true);
    }

    /** Returns whether the limit counts repetitions of an event ("three times"). */
    boolean isCount() {
        return count;
    }

    /** Returns the event without its count: "the user enters a wrong PIN three times" loses "three times". */
    String eventWithoutCount() {
        return EnglishGrammar.joinAll(text.substring(0, start), text.substring(end));
    }

    /** Returns the limit as a number of repetitions. */
    int repetitions() {
        return value.intValue();
    }

    /** Returns {@code n} written like the number in the requirement, followed by "time" or "times". */
    String times(int n) {
        String number = spelledOut && n < WORDS.size() ? WORDS.get(n) : String.valueOf(n);
        return number + (n == 1 ? " time" : " times");
    }

    /** Returns the smallest step of the value: 1 for whole numbers, 0.1 for one decimal place. */
    private BigDecimal below() {
        return value.subtract(BigDecimal.ONE.movePointLeft(Math.max(0, value.scale())));
    }

    /** Returns the phrase with the value at the limit. */
    String atLimit() {
        return phrase(value);
    }

    /** Returns the phrase with the value immediately below the limit. */
    String belowLimit() {
        return phrase(below());
    }

    /** Returns whether a value at the limit satisfies the relation. */
    boolean holdsAtLimit() {
        return relation == Relation.AT_LEAST || relation == Relation.AT_MOST;
    }

    /** Returns whether a value immediately below the limit satisfies the relation. */
    boolean holdsBelowLimit() {
        return relation == Relation.BELOW || relation == Relation.AT_MOST;
    }

    /** Returns the limit with its unit, for example "10 MB". */
    String limitWithUnit() {
        return withUnit(value);
    }

    /** Returns the value immediately below the limit with its unit. */
    String belowWithUnit() {
        return withUnit(below());
    }

    private String withUnit(BigDecimal number) {
        if (count) {
            return times(number.intValue());
        }
        Matcher unit = Pattern.compile("^\\s*(%|°\\s?\\p{L}?|(?:(?:consecutive|successive|failed|invalid|unsuccessful|concurrent|active)\\s+)+"
                + "(?:\\p{L}+\\s+){0,2}?\\p{L}{2,}s\\b|\\p{L}+)").matcher(unitText());
        String u = unit.find() ? unit.group().replaceAll("\\s+", " ") : "";
        return write(number) + singularIfOne(u, number);
    }

    /** Returns the text that starts with the unit; in "at least 8 and at most 20 characters" 8 has a remote unit. */
    private String unitText() {
        String rest = text.substring(end);
        Matcher shared = Pattern.compile("^\\s+(?:and|or|but)\\s+[^\\d]*" + NUMBER, Pattern.CASE_INSENSITIVE).matcher(rest);
        return shared.find() ? rest.substring(shared.end()) : rest;
    }

    private String phrase(BigDecimal number) {
        return EnglishGrammar.joinAll(text.substring(0, start), replacement + " " + write(number)
                + singularIfOne(text.substring(end), number));
    }

    private String write(BigDecimal number) {
        boolean word = spelledOut && number.intValue() < WORDS.size();
        return word ? WORDS.get(number.intValue()) : number.toPlainString();
    }

    private String singularIfOne(String rest, BigDecimal number) {
        if (number.signum() == 0 && value.compareTo(BigDecimal.ONE) == 0) {
            // "1 item" becomes "0 items".
            return rest.replaceFirst("^(\\s*\\p{Ll}{3,}(?<!s))\\b", "$1s");
        }
        if (number.compareTo(BigDecimal.ONE) != 0) {
            return rest;
        }
        Matcher m = Pattern.compile("^(\\s*(?:(?:consecutive|successive|failed|invalid|unsuccessful|concurrent|active)\\s+)*\\p{L}{3,}?)s\\b").matcher(rest);
        return m.find() ? m.group(1) + rest.substring(m.end()) : rest;
    }
}
