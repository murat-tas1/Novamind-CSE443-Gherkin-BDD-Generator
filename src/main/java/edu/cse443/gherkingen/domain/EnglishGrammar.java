package edu.cse443.gherkingen.domain;

import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Small, deterministic set of English word rules used to read and phrase requirements.
 *
 * <p>All rules are based on fixed word lists, so the same input always gives the same result and no
 * language service is needed (NFR-7, NFR-21).
 */
public final class EnglishGrammar {

    private static final Set<String> VERBS = words("abort accept access accompany achieve acknowledge activate adapt "
            + "add adjust advise alert align allow analyze answer appear append apply approve archive arrive ask assign "
            + "attach attempt audit authenticate authorize avoid back balance ban become begin block book borrow browse "
            + "build buy calculate call cancel capture change charge check choose classify clean clear click close collect "
            + "combine comment compare complete compose compress compute configure confirm connect consume contact contain "
            + "continue control convert copy correct count create customize cut deactivate debit decide decline decrease "
            + "decrypt deduct define delay delete deliver deny deploy deposit describe detect determine disable disconnect "
            + "discard dispatch display distribute do download draft drag draw drive drop duplicate edit eject email emit "
            + "enable encrypt end enforce engage enroll ensure enter erase escalate establish estimate evaluate exceed "
            + "exclude execute exist exit expire explain export extend extract fail fall fetch fill filter find finish "
            + "flag flash follow force format forward freeze generate get give go grant group guide halt handle have hear "
            + "help hide highlight hold identify ignore illuminate import improve include increase indicate inform "
            + "initiate insert inspect install integrate interrupt introduce invalidate invite issue join keep know lack "
            + "launch learn leave let light limit link list listen load locate lock log look lose lower maintain make "
            + "manage mark match measure meet merge migrate minimize modify monitor move mute navigate need notify obtain "
            + "occur offer open operate order organize output overwrite participate pass paste pause pay perform permit "
            + "pick place plan play populate post preserve press prevent preview print prioritize process produce prohibit "
            + "prompt propose protect provide publish pull purchase push put query quit raise rank rate reach read receive "
            + "recommend record recover redirect reduce refresh refund refuse register reject release reload remain remember "
            + "remind remove rename render renew rent reopen repeat replace reply report request require reschedule reserve "
            + "reset resize resolve respond restart restore restrict resume retain retrieve retry return reuse reveal "
            + "review revoke ring roll rotate route run satisfy save scan schedule scroll search secure see select sell "
            + "send separate serve set share ship show shut sign simulate skip sort sound specify split start stay stop "
            + "store stream submit subscribe suggest support suppress suspend swap switch synchronize tag take tell "
            + "terminate test throw track train transfer transform translate transmit travel trigger trim try turn type "
            + "unblock undo unlock unsubscribe update upgrade upload use validate verify view visit wait want warn watch "
            + "work write zoom be crash drift overheat leak time swipe scale tap hit touch double lift dial arm disarm "
            + "ventilate irrigate water feed cool heat dim brighten dispense vibrate accelerate brake inflate");

    private static final Set<String> AMBIGUOUS = words("requests attempts reports results orders searches files logs "
            + "records changes updates uploads downloads messages emails limits loads tests views lists prints inputs "
            + "displays calls links plans forms names users exports imports comments answers books posts rates sorts "
            + "tags types groups flags returns purchases payments charges notes counts checks runs deposits transfers "
            + "controls triggers sounds lights switches alerts reviews queries uses backs builds clicks scans signs "
            + "processes services levels works times deliveries drives stores tracks tasks");

    private static final Set<String> AUXILIARIES = words("is are was were am has have had can cannot could will would "
            + "does do did must may might should shall");

    private static final Set<String> DETERMINERS = words("a an the any all each every no some this that these those his "
            + "her its their your my our two three four five six seven eight nine ten both another one");

    private static final Set<String> PERSONS = words("user customer client admin administrator operator driver student "
            + "teacher instructor lecturer manager member guest patient doctor nurse employee librarian clerk visitor "
            + "developer tester analyst buyer seller passenger player owner author editor reader borrower subscriber "
            + "moderator supervisor technician engineer participant attendee organizer organiser staff cashier shopper "
            + "applicant candidate parent child pilot person people viewer reviewer approver tenant landlord courier "
            + "recipient sender caller agent faculty professor researcher farmer gardener accountant trainer coach "
            + "traveler traveller resident citizen voter officer merchant vendor supplier leader patron holder cardholder "
            + "maintainer planner designer scientist trader investor donor volunteer");

    private static final Map<String, String> PARTICIPLES = pairs("become become begin begun buy bought build built "
            + "choose chosen cut cut deal dealt do done draw drawn drive driven fall fallen feed fed find found forget "
            + "forgotten freeze frozen get got give given go gone have had hear heard hide hidden hit hit hold held "
            + "keep kept know known leave left let let light lit lose lost make made meet met overwrite overwritten pay "
            + "paid put put quit quit read read reset reset ring rung run run see seen sell sold send sent set set show "
            + "shown shut shut split split take taken tell told throw thrown undo undone write written be been "
            + "bring brought withdraw withdrawn");

    private static final Set<String> DOUBLING = words("stop submit log drop plan tag skip scan ship chat trim swap admit "
            + "permit transfer refer occur format cancel travel control ban tap dim zip");

    private static final Set<String> ADVERBS = words("not also always never only then still again once twice immediately "
            + "successfully just already later soon");

    private EnglishGrammar() {
    }

    private static Set<String> words(String list) {
        return new HashSet<>(Arrays.asList(list.split(" ")));
    }

    private static Map<String, String> pairs(String list) {
        String[] parts = list.split(" ");
        Map<String, String> result = new HashMap<>();
        for (int i = 0; i + 1 < parts.length; i += 2) {
            result.put(parts[i], parts[i + 1]);
        }
        return result;
    }

    // ---------------------------------------------------------------- word classes

    /** Returns whether {@code word} is a known verb in its base form. */
    public static boolean isVerb(String word) {
        return VERBS.contains(lower(word));
    }

    /** Returns whether {@code word} is an article, a possessive or a similar word before a noun. */
    public static boolean isDeterminer(String word) {
        return DETERMINERS.contains(lower(word));
    }

    /** Returns whether {@code word} is an auxiliary verb such as "is", "has" or "can". */
    public static boolean isAuxiliary(String word) {
        return AUXILIARIES.contains(lower(word));
    }

    /** Returns whether {@code word} is an adverb that can stand before a verb. */
    public static boolean isAdverb(String word) {
        String w = lower(word);
        return ADVERBS.contains(w) || w.length() > 4 && w.endsWith("ly") && !VERBS.contains(w);
    }

    /** Returns whether the noun phrase names a person or role. */
    public static boolean isPerson(String nounPhrase) {
        String[] parts = split(lower(nounPhrase));
        for (int i = parts.length - 1; i >= 0; i--) {
            String w = letters(parts[i]);
            if (PERSONS.contains(w) || w.endsWith("s") && PERSONS.contains(w.substring(0, w.length() - 1))) {
                return i == parts.length - 1;
            }
        }
        return false;
    }

    /** Returns whether the noun phrase is plural, judged by its last word. */
    public static boolean isPlural(String nounPhrase) {
        String[] parts = split(lower(nounPhrase));
        if (parts.length == 0) {
            return false;
        }
        if (lower(nounPhrase).contains(" and ")) {
            return true;
        }
        String w = letters(parts[parts.length - 1]);
        return w.equals("people") || w.length() > 3 && w.endsWith("s") && !w.endsWith("ss") && !w.endsWith("us") && !w.endsWith("is");
    }

    // ---------------------------------------------------------------- inflection

    /** Returns the base form of a third-person verb ("enters" to "enter"), or {@code null}. */
    public static String baseOfThirdPerson(String word) {
        String w = lower(word);
        switch (w) {
            case "is":
                return "be";
            case "has":
                return "have";
            case "does":
                return "do";
            case "goes":
                return "go";
            default:
                break;
        }
        if (w.endsWith("ies") && VERBS.contains(w.substring(0, w.length() - 3) + "y")) {
            return w.substring(0, w.length() - 3) + "y";
        }
        if (w.endsWith("s") && VERBS.contains(w.substring(0, w.length() - 1))) {
            return w.substring(0, w.length() - 1);
        }
        if (w.endsWith("es") && VERBS.contains(w.substring(0, w.length() - 2))) {
            return w.substring(0, w.length() - 2);
        }
        return null;
    }

    /** Returns the third-person form ("enter" to "enters"). */
    public static String thirdPerson(String base) {
        String w = lower(base);
        switch (w) {
            case "be":
                return "is";
            case "have":
                return "has";
            case "can":
                return "can";
            default:
                break;
        }
        if (w.endsWith("y") && w.length() > 1 && !isVowel(w.charAt(w.length() - 2))) {
            return w.substring(0, w.length() - 1) + "ies";
        }
        if (w.endsWith("s") || w.endsWith("sh") || w.endsWith("ch") || w.endsWith("x") || w.endsWith("z")
                || w.endsWith("o")) {
            return w + "es";
        }
        return w + "s";
    }

    /** Returns the past participle ("lock" to "locked", "send" to "sent"). */
    public static String participle(String base) {
        String w = lower(base);
        if (PARTICIPLES.containsKey(w)) {
            return PARTICIPLES.get(w);
        }
        if (w.endsWith("e")) {
            return w + "d";
        }
        if (w.endsWith("y") && w.length() > 1 && !isVowel(w.charAt(w.length() - 2))) {
            return w.substring(0, w.length() - 1) + "ied";
        }
        return doubled(w) + "ed";
    }

    /** Returns the -ing form ("submit" to "submitting"). */
    public static String gerund(String base) {
        String w = lower(base);
        if (w.equals("be") || w.equals("see")) {
            return w + "ing";
        }
        if (w.endsWith("e") && !w.endsWith("ee")) {
            return w.substring(0, w.length() - 1) + "ing";
        }
        if (Set.of("get", "set", "put", "cut", "run", "shut", "hit", "let", "quit", "reset", "split", "begin")
                .contains(w)) {
            return w + w.charAt(w.length() - 1) + "ing";
        }
        return doubled(w) + "ing";
    }

    private static String doubled(String w) {
        return DOUBLING.contains(w) ? w + w.charAt(w.length() - 1) : w;
    }

    private static boolean isVowel(char c) {
        return "aeiou".indexOf(c) >= 0;
    }

    // ---------------------------------------------------------------- clauses

    /**
     * Finds the predicate of a clause such as "the user enters a password".
     *
     * @return index of the verb in {@code words}, or -1 if no verb is recognized
     */
    public static int predicateIndex(List<String> words) {
        if (words.isEmpty()) {
            return -1;
        }
        int first = isDeterminer(words.get(0)) ? 2 : 1;
        boolean inRelativeClause = false;
        for (int i = first; i < words.size(); i++) {
            String w = letters(lower(words.get(i)));
            if (w.equals("that") || w.equals("which") || w.equals("who")) {
                inRelativeClause = true;
                continue;
            }
            if (!looksLikePredicate(words, i)) {
                continue;
            }
            if (inRelativeClause) {
                inRelativeClause = false;
                continue;
            }
            return i;
        }
        return -1;
    }

    private static boolean looksLikePredicate(List<String> words, int i) {
        String w = letters(lower(words.get(i)));
        if (isAuxiliary(w)) {
            return true;
        }
        if (baseOfThirdPerson(w) != null) {
            if (AMBIGUOUS.contains(w) && i + 1 < words.size()) {
                String next = letters(lower(words.get(i + 1)));
                boolean verbFollows = isAuxiliary(next)
                        || baseOfThirdPerson(next) != null && !AMBIGUOUS.contains(next)
                        || isVerb(next) && Character.isLowerCase(words.get(i + 1).charAt(0));
                return !verbFollows;
            }
            return true;
        }
        String previous = letters(lower(words.get(i - 1)));
        boolean pluralSubject = previous.equals("they") || previous.equals("we") || previous.equals("you")
                || isPlural(previous);
        return pluralSubject && isVerb(w);
    }

    /** Returns the subject of a clause, or an empty string if no verb is recognized. */
    public static String subjectOf(String clause) {
        List<String> words = Arrays.asList(split(clause));
        int p = predicateIndex(words);
        return p < 0 ? "" : join(words, 0, p);
    }

    /** Returns whether the text has a subject and a verb. */
    public static boolean isClause(String text) {
        return predicateIndex(Arrays.asList(split(text))) > 0;
    }

    /** Negates a clause; a negative clause becomes positive. */
    public static String negate(String clause) {
        String trimmed = clause.trim();
        // A quantity is negated itself: "more than 3 requests arrive" becomes "no more than 3 requests arrive".
        if (trimmed.matches("(?i)(more|fewer|less) than .*")) {
            return "no " + decapitalize(trimmed);
        }
        if (trimmed.matches("(?i)at least .*")) {
            return "fewer than " + trimmed.substring("at least ".length());
        }
        List<String> words = Arrays.asList(split(clause));
        int p = predicateIndex(words);
        if (p < 0) {
            return "it is not the case that " + clause.trim();
        }
        String subject = join(words, 0, p);
        String verb = lower(words.get(p));
        String next = p + 1 < words.size() ? lower(words.get(p + 1)) : "";
        boolean plural = isPlural(subject);
        if (verb.equals("cannot")) {
            return joinAll(subject, "can", join(words, p + 1));
        }
        if (isAuxiliary(verb) && next.equals("not")) {
            if (verb.equals("does") || verb.equals("do")) {
                String base = p + 2 < words.size() ? lower(words.get(p + 2)) : "do";
                return joinAll(subject, plural ? base : thirdPerson(base), join(words, p + 3));
            }
            return joinAll(subject, verb, join(words, p + 2));
        }
        if (verb.equals("can")) {
            return joinAll(subject, "cannot", join(words, p + 1));
        }
        if (isMainHave(verb, next)) {
            return joinAll(subject, plural ? "do not have" : "does not have", join(words, p + 1));
        }
        if (isAuxiliary(verb)) {
            return joinAll(subject, verb, "not", join(words, p + 1));
        }
        String base = baseOfThirdPerson(verb);
        if (base == null) {
            return joinAll(subject, "do not", verb, join(words, p + 1));
        }
        return joinAll(subject, "does not", base, join(words, p + 1));
    }

    /** Puts a clause into the present perfect: "the user enters X" becomes "the user has entered X". */
    public static String perfect(String clause) {
        List<String> words = Arrays.asList(split(clause));
        int p = predicateIndex(words);
        if (p < 0) {
            return clause;
        }
        String subject = join(words, 0, p);
        String verb = lower(words.get(p));
        String have = isPlural(subject) ? "have" : "has";
        if (verb.equals("is") || verb.equals("are")) {
            return joinAll(subject, have, "been", join(words, p + 1));
        }
        if (isAuxiliary(verb)) {
            return clause;
        }
        String base = baseOfThirdPerson(verb);
        return joinAll(subject, have, participle(base == null ? verb : base), join(words, p + 1));
    }

    /**
     * Turns a clause into an expectation: "the user can access X" becomes "the user should be able to
     * access X".
     *
     * @return the expectation, or {@code null} if no verb is recognized
     */
    public static String expectation(String clause) {
        List<String> words = Arrays.asList(split(clause));
        int p = predicateIndex(words);
        if (p < 0) {
            return null;
        }
        String subject = join(words, 0, p);
        String verb = lower(words.get(p));
        boolean negative = p + 1 < words.size() && lower(words.get(p + 1)).equals("not");
        String rest = join(words, p + (negative ? 2 : 1));
        String should = negative ? "should not" : "should";
        switch (verb) {
            case "is":
            case "are":
            case "am":
            case "was":
            case "were":
                return joinAll(subject, should, "be", rest);
            case "can":
            case "could":
            case "may":
            case "might":
                return joinAll(subject, should, "be able to", rest);
            case "cannot":
                return joinAll(subject, "should not be able to", rest);
            case "has":
            case "have":
            case "had":
                return joinAll(subject, should, "have", rest);
            case "do":
            case "does":
                return negative ? joinAll(subject, should, rest) : joinAll(subject, should, "do", rest);
            case "will":
            case "would":
            case "must":
            case "should":
            case "shall":
                return joinAll(subject, should, rest);
            default:
                String base = baseOfThirdPerson(verb);
                return joinAll(subject, should, base == null ? verb : base, rest);
        }
    }

    private static boolean isMainHave(String verb, String next) {
        if (!verb.equals("has") && !verb.equals("have")) {
            return false;
        }
        return !(next.endsWith("ed") || next.equals("been") || PARTICIPLES.containsValue(next));
    }

    // ---------------------------------------------------------------- phrases

    /** Removes a leading article. */
    public static String withoutArticle(String phrase) {
        return phrase.trim().replaceFirst("(?i)^(a|an|the)\\s+", "");
    }

    /** Puts "a" or "an" in front of the phrase. */
    public static String withIndefiniteArticle(String phrase) {
        String p = lower(phrase.trim());
        boolean vowelSound = !p.isEmpty() && isVowel(p.charAt(0))
                && !p.matches("(user|unique|unit|union|one|euro|usb|url|univers|utili).*");
        return (vowelSound ? "an " : "a ") + phrase.trim();
    }

    /** Makes the first letter upper case. */
    public static String capitalize(String text) {
        return text.isEmpty() ? text : text.substring(0, 1).toUpperCase(Locale.ENGLISH) + text.substring(1);
    }

    /** Makes the first letter lower case unless the first word is an acronym or a single capital. */
    public static String decapitalize(String text) {
        if (text.length() < 2 || Character.isUpperCase(text.charAt(1)) || text.startsWith("I ")) {
            return text;
        }
        return text.substring(0, 1).toLowerCase(Locale.ENGLISH) + text.substring(1);
    }

    /** Joins the non-empty parts with single spaces. */
    public static String joinAll(String... parts) {
        StringBuilder sb = new StringBuilder();
        for (String part : parts) {
            if (!part.isBlank()) {
                sb.append(sb.length() == 0 ? "" : " ").append(part.trim());
            }
        }
        return sb.toString();
    }

    /** Splits text at white space. */
    public static String[] split(String text) {
        return text.isBlank() ? new String[0] : text.trim().split("\\s+");
    }

    private static String join(List<String> words, int from) {
        return join(words, from, words.size());
    }

    private static String join(List<String> words, int from, int to) {
        return from >= to ? "" : String.join(" ", words.subList(from, to));
    }

    private static String letters(String word) {
        return word.replaceAll("^[^\\p{L}\\p{N}]+|[^\\p{L}\\p{N}]+$", "");
    }

    private static String lower(String text) {
        return text.toLowerCase(Locale.ENGLISH);
    }
}
