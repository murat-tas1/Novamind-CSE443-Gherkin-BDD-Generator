package edu.cse443.gherkingen.generation;

import edu.cse443.gherkingen.domain.ConditionKind;
import edu.cse443.gherkingen.domain.EnglishGrammar;
import edu.cse443.gherkingen.domain.RequirementModel;
import edu.cse443.gherkingen.domain.SyntaxNode;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/** A user action that supplies data, found in the trigger or in the action of a requirement. */
final class SuppliedInput {

    private static final Set<String> INPUT_VERBS = Set.of("enter", "submit", "provide", "type", "fill", "upload",
            "import", "send", "register", "log", "sign", "pay", "search", "confirm", "add", "set", "change", "update",
            "edit", "attach", "insert", "scan", "apply", "book", "create", "transfer", "reset", "input", "save",
            "reserve", "order", "subscribe", "verify", "unlock", "swipe", "authenticate", "place", "publish", "post",
            "filter", "schedule");

    private static final Set<String> EDITING_VERBS = Set.of("change", "update", "edit", "reset", "set");

    private final String subject;
    private final String verb;
    private final String object;
    private final InputPhrase phrase;
    private final SyntaxNode source;

    private SuppliedInput(String subject, String verb, String object, InputPhrase phrase, SyntaxNode source) {
        this.subject = subject;
        this.verb = verb;
        this.object = object;
        this.phrase = phrase;
        this.source = source;
    }

    /** Finds the supplied data; empty if the requirement already describes a defect or no person acts. */
    static Optional<SuppliedInput> find(RequirementModel m) {
        if (!m.conditions(ConditionKind.UNWANTED_CONDITION).isEmpty() || m.actor().isSystem()) {
            return Optional.empty();
        }
        if (m.trigger() != null) {
            String event = EnglishGrammar.decapitalize(m.trigger().getEvent());
            List<String> words = Arrays.asList(EnglishGrammar.split(event));
            int p = EnglishGrammar.predicateIndex(words);
            String base = p < 0 ? null : EnglishGrammar.baseOfThirdPerson(words.get(p));
            if (base == null || !EnglishGrammar.isPerson(String.join(" ", words.subList(0, p)))) {
                return Optional.empty();
            }
            return create(String.join(" ", words.subList(0, p)), base,
                    String.join(" ", words.subList(p + 1, words.size())), m.trigger());
        }
        return m.expectedBehaviors().isEmpty() ? create("the user", m.actions().get(0).getVerb(),
                m.actions().get(0).getObject(), m.actions().get(0)) : Optional.empty();
    }

    private static Optional<SuppliedInput> create(String subject, String verb, String object, SyntaxNode source) {
        if (!INPUT_VERBS.contains(verb)) {
            return Optional.empty();
        }
        return InputPhrase.find(object).map(i -> new SuppliedInput(subject, verb, object, i, source));
    }

    InputPhrase phrase() {
        return phrase;
    }

    SyntaxNode source() {
        return source;
    }

    String operation(StepPhraser p) {
        return p.operationName(verb, object);
    }

    /** Returns the event with valid or invalid data. */
    String withData(boolean valid) {
        String action = subject + " " + EnglishGrammar.thirdPerson(verb);
        return EDITING_VERBS.contains(verb) && phrase.isDirectObject()
                ? EnglishGrammar.joinAll(action, object, valid ? "using valid data" : "using invalid data")
                : EnglishGrammar.joinAll(action, phrase.qualified(valid));
    }

    /** Returns the event without the main item: "the user logs in without entering a password". */
    String withoutMainItem() {
        String action = phrase.isDirectObject() ? "continues"
                : EnglishGrammar.joinAll(EnglishGrammar.thirdPerson(verb), phrase.before());
        return EnglishGrammar.joinAll(subject, action, "without", phrase.supplyingMainItem());
    }

    /** Returns the acting person with article. */
    String subject() {
        return subject.replaceFirst("(?i)^(a|an)\\s", "the ");
    }
}
