package edu.cse443.gherkingen.generation;

import edu.cse443.gherkingen.domain.ActionNode;
import edu.cse443.gherkingen.domain.ActorNode;
import edu.cse443.gherkingen.domain.ConditionKind;
import edu.cse443.gherkingen.domain.ConditionNode;
import edu.cse443.gherkingen.domain.EnglishGrammar;
import edu.cse443.gherkingen.domain.ExpectedBehaviorNode;
import edu.cse443.gherkingen.domain.OutcomeNode;
import edu.cse443.gherkingen.domain.RequirementModel;
import edu.cse443.gherkingen.domain.RequirementNode;
import edu.cse443.gherkingen.domain.SyntaxNode;
import edu.cse443.gherkingen.domain.SyntaxNodeVisitor;
import edu.cse443.gherkingen.domain.TriggerNode;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Composes step texts and titles from syntax nodes (FR-33). Stateless and deterministic. */
public final class StepPhraser {

    private static final Set<String> NOT_PASSIVE = Set.of("be", "have", "remain", "stay", "wait", "work", "run",
            "respond", "return", "support", "ensure", "contain", "include", "comply", "exceed", "need", "become",
            "continue", "log", "sign", "shut", "switch", "turn", "take", "go", "move", "limit", "prevent", "provide");
    private static final Set<String> WITH_INFINITIVE =
            Set.of("allow", "enable", "require", "ask", "prompt", "permit", "force", "invite", "remind");
    private static final Set<String> PARTICLES = Set.of("in", "out", "up", "off", "on", "to", "with", "for", "from",
            "at", "as", "into", "back", "down", "that", "between", "by", "about", "over", "when", "if", "via");
    private static final Pattern FIRST_PREPOSITION = Pattern.compile(
            "\\s+(?:to|for|with|in|on|from|that|which|when|by|at|into|via|using|as|after|before|within|without"
                    + "|through|per|until|unless|because|during|containing|including|if)\\s+", Pattern.CASE_INSENSITIVE);
    private static final Map<String, String> NOUNS = Map.ofEntries(Map.entry("log in", "Login"),
            Map.entry("sign in", "Sign-in"), Map.entry("log out", "Logout"), Map.entry("sign up", "Registration"),
            Map.entry("register", "Registration"), Map.entry("upload", "Upload"), Map.entry("import", "Import"),
            Map.entry("export", "Export"), Map.entry("search", "Search"), Map.entry("pay", "Payment"),
            Map.entry("book", "Booking"), Map.entry("order", "Order"), Map.entry("reserve", "Reservation"),
            Map.entry("submit", "Submission"), Map.entry("reset", "Reset"), Map.entry("update", "Update"),
            Map.entry("change", "Change"), Map.entry("delete", "Deletion"), Map.entry("subscribe", "Subscription"));

    // ---------------------------------------------------------------- steps

    /** Returns the text of a context step for a condition or actor. */
    public String context(SyntaxNode node) {
        ContextPhrase phrase = new ContextPhrase();
        node.accept(phrase);
        return phrase.text;
    }

    /** Returns the Given text that follows from the actor alone. */
    public String actorContext(RequirementModel model) {
        ActorNode actor = model.actor();
        if (model.system() == null) {
            return context(actor);
        }
        if (actor.isSystem() && EnglishGrammar.isPerson(actor.getName())) {
            return systemName(model) + " has access to the system";
        }
        return actor.isSystem() ? systemName(model) + " is in normal operation"
                : "the " + EnglishGrammar.decapitalize(actor.getName()) + " has access to " + systemName(model);
    }

    /** Returns the text of the event step: the trigger, or the action of the user if there is none. */
    public String event(TriggerNode trigger, ActionNode action) {
        return trigger != null ? EnglishGrammar.decapitalize(trigger.getEvent()) : userDoes(action, action.getObject());
    }

    /** Returns "the user verbs object". */
    String userDoes(ActionNode action, String object) {
        return EnglishGrammar.joinAll("the user", EnglishGrammar.thirdPerson(action.getVerb()), secondVerb(object));
    }

    /** Conjugates the second verb of "approve or reject". */
    private String secondVerb(String object) {
        String[] words = EnglishGrammar.split(object);
        boolean second = words.length > 1 && (words[0].equals("or") || words[0].equals("and"))
                && EnglishGrammar.isVerb(words[1]);
        return second ? words[0] + " " + EnglishGrammar.thirdPerson(words[1])
                + object.substring(words[0].length() + 1 + words[1].length()) : object;
    }

    /** Returns the event for a requirement that names no trigger. */
    String relevantAction(RequirementModel model) {
        ActionNode action = model.actions().get(0);
        String object = action.getObject();
        if (WITH_INFINITIVE.contains(action.getVerb())) {
            Matcher m = Pattern.compile("^(.*?)\\s+to\\s+(.+)$").matcher(object);
            if (m.find()) {
                return m.group(1) + (EnglishGrammar.isPlural(m.group(1)) ? " try to " : " tries to ") + m.group(2);
            }
        }
        if (!model.conditions(ConditionKind.STATE).isEmpty()) {
            return systemName(model) + " evaluates the current state";
        }
        if (NOT_PASSIVE.contains(action.getVerb()) || object.isBlank()) {
            return systemName(model) + " is used";
        }
        boolean negative = isNegative(model.expectedBehaviors().get(0).getResponse());
        return "an operation that would " + (negative ? "otherwise " : "") + action.phrase() + " is requested";
    }

    /** Returns the response as an expectation about the system. */
    public String outcome(RequirementModel model, ExpectedBehaviorNode behavior) {
        return systemName(model) + " " + outcome(behavior);
    }

    /** Returns "should" followed by the response. */
    public String outcome(ExpectedBehaviorNode behavior) {
        String response = behavior.getResponse();
        return isNegative(response) && response.toLowerCase(Locale.ENGLISH).startsWith("never ")
                ? "should not " + response.substring(6) : "should " + response;
    }

    /** Returns the response as completed: "the system should have sent a confirmation e-mail". */
    String completed(RequirementModel model, ExpectedBehaviorNode behavior) {
        return model.actions().stream()
                .filter(a -> a.getSpan().equals(behavior.getSpan()) && !isNegative(behavior.getResponse())).findFirst()
                .map(a -> EnglishGrammar.joinAll(systemName(model), "should have",
                        EnglishGrammar.participle(a.getVerb()), a.getObject()))
                .orElse(outcome(model, behavior));
    }

    /** Returns the benefit as an expectation. */
    public String outcome(OutcomeNode outcome) {
        String expectation = EnglishGrammar.expectation(outcome.getDescription());
        return expectation != null ? expectation
                : "the following benefit should be achieved: " + outcome.getDescription();
    }

    /** Returns a constraint as an expectation, for example "the user account should remain locked for 15 minutes". */
    String constraint(ConditionNode constraint, ActionNode action) {
        String text = constraint.getExpression();
        String lower = text.toLowerCase(Locale.ENGLISH);
        if (lower.startsWith("every")) {
            return "this should be repeated " + text;
        }
        if (lower.startsWith("for")) {
            String object = directObject(action);
            return object.isEmpty() ? "this should last " + text.replaceFirst("(?i)^for\\s+", "")
                    : object + " should remain " + EnglishGrammar.participle(action.getVerb()) + " " + text;
        }
        return "this should happen " + text;
    }

    /** Negates an expectation ("should" to "should not") or a clause. */
    public String negate(String text) {
        if (text.contains(" should not ")) {
            return text.replaceFirst(" should not ", " should ");
        }
        return text.contains(" should ") ? text.replaceFirst(" should ", " should not ") : EnglishGrammar.negate(text);
    }

    /** Returns the system with its article, for example "the authentication service". */
    String systemName(RequirementModel model) {
        ActorNode system = model.system();
        if (system == null) {
            return "the system";
        }
        String source = system.getSpan().in(model.sourceText());
        boolean article = source.matches("(?is)^(a|an|the)\\s.*");
        return article ? "the " + system.getName() : system.getName();
    }

    // ---------------------------------------------------------------- titles

    /** Returns the feature name, derived from the capability of the requirement (FR-35). */
    public String featureTitle(RequirementModel model) {
        ActionNode action = model.actions().get(0);
        String phrase = action.phrase();
        if (!model.expectedBehaviors().isEmpty()) {
            phrase = model.expectedBehaviors().get(0).getResponse();
        } else {
            phrase = phrase.replaceAll("(?i)\\b(with|using)\\s+the\\s+", "$1 ");
        }
        return isNegative(phrase) ? "Do not " + phrase.substring(phrase.indexOf(' ') + 1)
                : EnglishGrammar.capitalize(phrase);
    }

    /** Returns the title of the successful flow of a user action. */
    String successTitle(RequirementModel model) {
        ActionNode action = model.actions().get(0);
        return EnglishGrammar.capitalize(model.actor().getName()) + " "
                + EnglishGrammar.thirdPerson(action.getVerb()) + " "
                + (secondVerb(shortObject(action)) + " successfully").trim();
    }

    /**
     * Returns a title such as "User account is locked".
     *
     * @param opposite whether the title states that the response does not happen
     */
    String responseTitle(RequirementModel model, boolean opposite) {
        ActionNode action = model.actions().get(0);
        boolean negative = isNegative(model.expectedBehaviors().get(0).getResponse()) != opposite;
        if (WITH_INFINITIVE.contains(action.getVerb()) && action.getObject().contains(" to ")) {
            int to = action.getObject().indexOf(" to ");
            return passive(action.getObject().substring(0, to), action.getVerb(), negative)
                    + action.getObject().substring(to);
        }
        String object = directObject(action);
        if (!object.isEmpty()) {
            return passive(object, action.getVerb(), negative);
        }
        String system = EnglishGrammar.withoutArticle(systemName(model));
        String verb = action.getVerb();
        String predicate;
        if (verb.equals("be")) {
            predicate = negative ? "is not" : "is";
        } else {
            predicate = negative ? "does not " + verb : EnglishGrammar.thirdPerson(verb);
        }
        return EnglishGrammar.capitalize(EnglishGrammar.joinAll(system, predicate, action.getObject()));
    }

    private String passive(String object, String verb, boolean negative) {
        String noun = EnglishGrammar.withoutArticle(object);
        String be = EnglishGrammar.isPlural(noun) ? " are " : " is ";
        return EnglishGrammar.capitalize(noun) + be + (negative ? "not " : "") + EnglishGrammar.participle(verb);
    }

    /** Returns the name of the user's operation, for example "Login"; "Request" if there is no short name. */
    String operationName(String verb, String object) {
        String particle = EnglishGrammar.split(object).length == 0 ? "" : EnglishGrammar.split(object)[0];
        String phrasal = NOUNS.get(verb + " " + particle);
        return phrasal != null ? phrasal : NOUNS.getOrDefault(verb, "Request");
    }

    /** Returns the object without prepositional phrases, or "" if the verb has no direct object. */
    private String directObject(ActionNode action) {
        String object = action.getObject();
        String[] words = EnglishGrammar.split(object);
        if (words.length == 0 || NOT_PASSIVE.contains(action.getVerb())
                || PARTICLES.contains(words[0].toLowerCase(Locale.ENGLISH))
                || EnglishGrammar.isAdverb(words[0])) {
            return "";
        }
        return beforePreposition(object).replaceFirst("\\s+\\p{L}{3,}ly$", "");
    }

    /** Removes comparisons such as "up to" that make no sense in a shortened phrase. */
    private String withoutComparison(String object) {
        return object.replaceAll("(?i)\\b(?:up to|at least|at most|exactly|more than|less than|fewer than)\\s+(?=\\S*\\d"
                + "|one|two|three|four|five|six|seven|eight|nine|ten)", "");
    }

    private String shortObject(ActionNode action) {
        String object = withoutComparison(action.getObject());
        String[] words = EnglishGrammar.split(object);
        if (words.length > 1 && PARTICLES.contains(words[0])) {
            String rest = object.substring(words[0].length()).trim();
            boolean prepositionFollows = PARTICLES.contains(words[1]) || words[1].equals("using");
            boolean phrasal = Set.of("log", "sign").contains(action.getVerb());
            return prepositionFollows || phrasal ? words[0] : words[0] + " " + beforePreposition(rest);
        }
        return beforePreposition(object);
    }

    private String beforePreposition(String text) {
        Matcher m = FIRST_PREPOSITION.matcher(text);
        String result = m.find() && m.start() > 0 ? text.substring(0, m.start()) : text;
        // "passwords of at least 8 characters" is shortened to "passwords".
        result = result.replaceFirst("(?i)\\s+(?:of\\s+)?(?:up to|at least|at most|more than|less than|fewer than|up)\\b.*$",
                "");
        return result.replaceAll("[,.;]$", "");
    }

    static boolean isNegative(String response) {
        return response.toLowerCase(Locale.ENGLISH).matches("(?s)(not|never)\\s.*");
    }

    /** Visitor that phrases the nodes that can become context steps. */
    private static final class ContextPhrase implements SyntaxNodeVisitor {
        private String text = "";

        @Override
        public void visit(RequirementNode node) {
            text = "the requirement \"" + node.getTitle() + "\" applies";
        }

        @Override
        public void visit(ActorNode node) {
            text = node.isSystem() ? "the " + node.getName() + " is in normal operation"
                    : node.getName().equalsIgnoreCase("user") ? "the user has access to the system"
                    : "the user is " + EnglishGrammar.withIndefiniteArticle(EnglishGrammar.decapitalize(node.getName()));
        }

        @Override
        public void visit(ActionNode node) {
            text = "the user can " + node.phrase();
        }

        @Override
        public void visit(ConditionNode node) {
            String expression = EnglishGrammar.decapitalize(node.getExpression());
            if (EnglishGrammar.isClause(expression)) {
                text = expression;
            } else if (node.getKind() == ConditionKind.FEATURE_OPTION) {
                text = expression + " is included";
            } else {
                text = "the following state applies: " + expression;
            }
        }

        @Override
        public void visit(TriggerNode node) {
            text = EnglishGrammar.perfect(EnglishGrammar.decapitalize(node.getEvent()));
        }

        @Override
        public void visit(ExpectedBehaviorNode node) {
            text = "the system should " + node.getResponse();
        }

        @Override
        public void visit(OutcomeNode node) {
            text = node.getDescription();
        }
    }
}
