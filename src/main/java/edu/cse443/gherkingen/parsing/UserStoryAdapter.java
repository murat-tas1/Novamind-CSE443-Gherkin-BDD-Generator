package edu.cse443.gherkingen.parsing;

import edu.cse443.gherkingen.domain.ActionNode;
import edu.cse443.gherkingen.domain.ActorNode;
import edu.cse443.gherkingen.domain.EnglishGrammar;
import edu.cse443.gherkingen.domain.ErrorCode;
import edu.cse443.gherkingen.domain.OutcomeNode;
import edu.cse443.gherkingen.domain.Requirement;
import edu.cse443.gherkingen.domain.RequirementModel;
import edu.cse443.gherkingen.domain.UserStory;
import java.util.List;
import java.util.Locale;

/** Adapts a {@link UserStory} to the common model and turns the first person into the third person. */
public final class UserStoryAdapter implements FormatAdapter {

    private static final String ACTOR = "the user";

    @Override
    public RequirementModel adapt(Requirement requirement) {
        UserStory story = (UserStory) requirement;
        RequirementModel.Draft draft = RequirementModel.draft(story)
                .description("As " + EnglishGrammar.withIndefiniteArticle(story.getRole())
                        + "\nI want " + oneLine(story.getCapability())
                        + "\nSo that " + oneLine(story.getBenefit()));
        addHints(story, draft);
        if (!story.getRole().isBlank()) {
            draft.add(new ActorNode(draft.nextId(), story.getRoleSpan(), oneLine(story.getRole()), false));
        }
        ActionNode action = splitCapability(story, draft.nextId());
        if (action != null) {
            draft.add(action);
        }
        if (!story.getBenefit().isBlank()) {
            draft.add(new OutcomeNode(draft.nextId(), story.getBenefitSpan(),
                    thirdPerson(oneLine(story.getBenefit()))));
        }
        return draft.build();
    }

    /** Splits "to log in with my e-mail" into the verb "log" and the object "in with the e-mail". */
    private ActionNode splitCapability(UserStory story, String nodeId) {
        String text = oneLine(story.getCapability());
        String phrase = text.replaceFirst("(?i)^to\\s+be\\s+able\\s+to\\b\\s*", "to ")
                .replaceFirst("(?i)^the\\s+ability\\s+to\\b\\s*", "to ");
        if (phrase.isBlank() || phrase.trim().equalsIgnoreCase("to")) {
            return null;
        }
        String verb;
        String object;
        if (phrase.toLowerCase(Locale.ENGLISH).startsWith("to ")) {
            String[] words = EnglishGrammar.split(phrase.substring(3));
            int i = ResponseParser.verbIndex(words);
            if (i >= words.length || EnglishGrammar.isDeterminer(words[i])) {
                return null;
            }
            verb = ResponseParser.clean(words[i]).toLowerCase(Locale.ENGLISH);
            object = String.join(" ", List.of(words).subList(i + 1, words.length));
        } else {
            // "I want a monthly report" names a thing, so the action is to request it; "I want the system to
            // notify me" names another actor, so the action is to let it act.
            object = phrase.replaceFirst("(?i)^((?:the|a|an|my)\\s+\\S+(?:\\s+\\S+)?)\\s+to\\s+(\\S+)", "$1 $2");
            verb = object.equals(phrase) ? "request" : "let";
        }
        return new ActionNode(nodeId, story.getCapabilitySpan(), verb, pronouns(object));
    }

    /** Rewrites a first-person clause: "I can access my dashboard" to "the user can access the dashboard". */
    static String thirdPerson(String clause) {
        String[] words = EnglishGrammar.split(clause);
        StringBuilder sb = new StringBuilder();
        boolean verbExpected = false;
        for (String word : words) {
            String result = word;
            if (word.equals("I") || word.equalsIgnoreCase("we")) {
                result = ACTOR;
                verbExpected = true;
            } else if (verbExpected && !EnglishGrammar.isAdverb(word)) {
                result = conjugate(word);
                verbExpected = false;
            }
            sb.append(sb.length() == 0 ? "" : " ").append(result);
        }
        String text = pronouns(sb.toString()).replaceAll("(?i)^to\\s+", ACTOR + " can ");
        return EnglishGrammar.decapitalize(text);
    }

    private static String conjugate(String word) {
        switch (word.toLowerCase(Locale.ENGLISH)) {
            case "am":
            case "are":
                return "is";
            case "do":
                return "does";
            case "don't":
            case "don’t":
                return "does not";
            case "can't":
            case "can’t":
                return "cannot";
            case "won't":
            case "won’t":
                return "will not";
            default:
                return EnglishGrammar.isAuxiliary(word) && !word.equalsIgnoreCase("have") || !EnglishGrammar.isVerb(word)
                        ? word : EnglishGrammar.thirdPerson(word);
        }
    }

    private static String pronouns(String text) {
        return text.replaceAll("(?i)\\b(?:my|our)\\b", "the")
                .replaceAll("(?i)\\bmyself\\b", "themselves")
                .replaceAll("(?i)\\bthe\\s+own\\b", "the")
                .replaceAll("\\bme\\b", ACTOR)
                .replaceAll("\\bus\\b", "the users")
                .replaceAll("\\bI am\\b", ACTOR + " is")
                .replaceAll("\\bI have\\b", ACTOR + " has")
                .replaceAll("\\bI\\b", ACTOR);
    }

    private static String oneLine(String text) {
        return text.replaceAll("\\s+", " ").trim();
    }

    private void addHints(UserStory story, RequirementModel.Draft draft) {
        String role = story.getRole().isBlank() ? "registered user" : oneLine(story.getRole());
        String capability = story.getCapability().isBlank() ? "to search for a product" : oneLine(story.getCapability());
        String benefit = story.getBenefit().isBlank() ? "I can reach my goal" : oneLine(story.getBenefit());
        String corrected = "\"As " + EnglishGrammar.withIndefiniteArticle(role) + ", I want " + capability
                + ", so that " + benefit + ".\"";
        draft.hint(ErrorCode.MISSING_ACTOR, "The user story does not name a role after \"As a\".",
                "Add the role, e.g. " + corrected);
        draft.hint(ErrorCode.MISSING_ACTION, "The user story does not name an action after \"I want\".",
                "Describe what the user wants to do, e.g. "
                        + (story.getCapability().isBlank() ? corrected : "\"I want to search for a product\""));
        draft.hint(ErrorCode.INCOMPLETE_EXPECTED_BEHAVIOR,
                "The user story does not state a benefit after \"so that\", so there is no result to check.",
                "Add the benefit, e.g. " + corrected);
    }
}
