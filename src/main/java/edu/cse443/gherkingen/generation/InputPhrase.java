package edu.cse443.gherkingen.generation;

import edu.cse443.gherkingen.domain.EnglishGrammar;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

/** The data that a user supplies in an action, such as "my e-mail and password". */
final class InputPhrase {

    private static final Set<String> DATA = Set.of("e-mail", "email", "password", "passphrase", "username", "credentials",
            "pin", "code", "number", "address", "date", "form", "details", "information", "data", "file", "amount",
            "quantity", "id", "card", "query", "name", "photo", "image", "value", "coupon", "url", "input", "keyword",
            "fingerprint", "barcode", "receipt", "application");
    private static final Set<String> UNCOUNTABLE = Set.of("credentials", "details", "information", "data");
    private static final Set<String> STOP = Set.of("with", "using", "by", "in", "on", "to", "of", "for", "from", "and",
            "or", "via", "into", "at", "through", "than", "exactly", "without", "entering");
    private static final Set<String> CLAUSE_START = Set.of("that", "which", "when", "while", "before", "after", "if",
            "as", "within", "during", "again");
    private static final Set<String> QUALIFIED = Set.of("invalid", "incorrect", "wrong", "missing", "expired", "empty",
            "valid", "correct", "unknown", "duplicate", "blank", "no", "exceeds", "existing");

    private final List<String> words;
    private final int from;
    private final int to;
    private final List<String> items;

    private InputPhrase(List<String> words, int from, int to, List<String> items) {
        this.words = words;
        this.from = from;
        this.to = to;
        this.items = items;
    }

    /** Finds the supplied data in the part of an action that follows the verb. */
    static Optional<InputPhrase> find(String object) {
        List<String> words = Arrays.asList(EnglishGrammar.split(object));
        for (String word : words) {
            if (QUALIFIED.contains(norm(word)) || word.matches(".*\\d.*")) {
                return Optional.empty();
            }
        }
        int head = nextHead(words, 0);
        if (head < 0) {
            return Optional.empty();
        }
        int from = startOf(words, head);
        List<String> items = new ArrayList<>();
        items.add(item(words, from, head));
        int to = head + 1;
        while (true) {
            int next = nextHead(words, to);
            boolean joined = next > 0 && next - to <= 4
                    && (words.get(to).equals("and") || words.get(to).equals("or") || words.get(to - 1).endsWith(","));
            if (!joined) {
                break;
            }
            int begin = words.get(to).equals("and") || words.get(to).equals("or") ? to + 1 : to;
            items.add(item(words, Math.max(begin, startOf(words, next)), next));
            to = next + 1;
        }
        if (to < words.size() && !words.get(to - 1).endsWith(",") && !STOP.contains(norm(words.get(to)))
                && !EnglishGrammar.isAdverb(words.get(to)) && !CLAUSE_START.contains(norm(words.get(to)))) {
            // "a password reset": the data word only modifies another noun.
            return Optional.empty();
        }
        return Optional.of(new InputPhrase(words, from, to, items));
    }

    private static int nextHead(List<String> words, int from) {
        for (int i = from; i < words.size(); i++) {
            // "e-mail address": the last data word of a group is the head.
            if (DATA.contains(norm(words.get(i)))) {
                int head = i;
                while (!words.get(head).endsWith(",") && head + 1 < words.size()
                        && DATA.contains(norm(words.get(head + 1)))) {
                    head++;
                }
                return head;
            }
        }
        return -1;
    }

    private static int startOf(List<String> words, int head) {
        int i = head;
        while (i > 0 && head - i < 3 && !STOP.contains(norm(words.get(i - 1))) && !words.get(i - 1).endsWith(",")
                && !EnglishGrammar.isDeterminer(words.get(i))) {
            i--;
        }
        return i;
    }

    private static String item(List<String> words, int from, int head) {
        int start = EnglishGrammar.isDeterminer(words.get(from)) ? from + 1 : from;
        return String.join(" ", words.subList(Math.min(start, head), head + 1)).replaceAll("[,.]$", "");
    }

    private static String norm(String word) {
        return word.toLowerCase(Locale.ENGLISH).replaceAll("[^\\p{L}-]", "");
    }

    /** Returns the text with "a valid …" or "an invalid …" in place of the supplied data. */
    String qualified(boolean valid) {
        String joined = joinItems(valid ? "and" : "or");
        String adjective = valid ? "valid " : "invalid ";
        String phrase = isUncountable(items.get(0)) ? adjective + joined
                : EnglishGrammar.withIndefiniteArticle(adjective + joined);
        return EnglishGrammar.joinAll(String.join(" ", words.subList(0, from)), phrase,
                String.join(" ", words.subList(to, words.size())));
    }

    private String joinItems(String conjunction) {
        int last = items.size() - 1;
        return last == 0 ? items.get(0)
                : String.join(", ", items.subList(0, last)) + " " + conjunction + " " + items.get(last);
    }

    /** Returns the last item, which is the one left out in the missing-information flow. */
    String mainItem() {
        return items.get(items.size() - 1);
    }

    /** Returns a short name for invalid data: "invalid credentials" or "an invalid file". */
    String invalidSummary() {
        boolean login = items.size() > 1 && items.stream().anyMatch(i -> norm(i).endsWith("password"));
        if (login) {
            return "invalid credentials";
        }
        return items.size() > 1 || isUncountable(mainItem()) ? "invalid " + joinItems("or")
                : "an invalid " + mainItem();
    }

    /** Returns the words before the data without a trailing preposition: "in with my password" gives "in". */
    String before() {
        List<String> prefix = new ArrayList<>(words.subList(0, from));
        while (!prefix.isEmpty() && Set.of("with", "using", "by", "via", "entering", "providing")
                .contains(norm(prefix.get(prefix.size() - 1)))) {
            prefix.remove(prefix.size() - 1);
        }
        return String.join(" ", prefix);
    }

    /** Returns whether the data is the direct object of the verb. */
    boolean isDirectObject() {
        return from == 0;
    }

    /** Returns "entering a password", "selecting a file" or a similar phrase for the main item. */
    String supplyingMainItem() {
        String item = mainItem();
        String head = norm(item.substring(item.lastIndexOf(' ') + 1));
        String verb;
        if (Set.of("file", "photo", "image", "card").contains(head)) {
            verb = "selecting ";
        } else if (Set.of("form", "application", "fingerprint", "receipt").contains(head)) {
            verb = "completing ";
        } else {
            verb = "entering ";
        }
        return verb + (isUncountable(item) ? "the " + item : EnglishGrammar.withIndefiniteArticle(item));
    }

    /** Returns "is" or "are" for the main item. */
    String verbForMainItem() {
        String item = norm(mainItem().substring(mainItem().lastIndexOf(' ') + 1));
        return item.equals("credentials") || item.equals("details") ? "are" : "is";
    }

    private static boolean isUncountable(String item) {
        return UNCOUNTABLE.contains(norm(item.substring(item.lastIndexOf(' ') + 1)));
    }
}
