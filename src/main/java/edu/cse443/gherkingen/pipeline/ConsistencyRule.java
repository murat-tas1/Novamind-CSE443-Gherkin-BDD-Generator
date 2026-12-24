package edu.cse443.gherkingen.pipeline;

import edu.cse443.gherkingen.domain.ConditionKind;
import edu.cse443.gherkingen.domain.ConditionNode;
import edu.cse443.gherkingen.domain.ErrorCode;
import edu.cse443.gherkingen.domain.ExpectedBehaviorNode;
import edu.cse443.gherkingen.domain.InputError;
import edu.cse443.gherkingen.domain.RequirementModel;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Reports a warning if two elements that hold at the same time contradict each other (FR-23). Conditions
 * are compared with conditions and responses with responses; a trigger may well reverse a state.
 */
public final class ConsistencyRule implements ValidationRule {

    private static final String[][] OPPOSITES = {
        {"unlock", "lock"}, {"unlocked", "locked"}, {"disable", "enable"}, {"disabled", "enabled"},
        {"close", "open"}, {"closed", "open"}, {"stop", "start"}, {"hide", "show"}, {"hide", "display"},
        {"reject", "accept"}, {"deny", "allow"}, {"deny", "grant"}, {"logged out", "logged in"},
        {"signed out", "signed in"}, {"offline", "online"}, {"inactive", "active"}, {"invalid", "valid"},
        {"disconnected", "connected"}, {"deactivate", "activate"}, {"decrease", "increase"},
        {"delete", "keep"}, {"off", "on"}, {"empty", "full"}, {"unavailable", "available"},
    };

    @Override
    public Optional<InputError> check(RequirementModel model) {
        List<String> conditions = new ArrayList<>();
        for (ConditionKind kind : List.of(ConditionKind.STATE, ConditionKind.PRECONDITION,
                ConditionKind.FEATURE_OPTION, ConditionKind.UNWANTED_CONDITION)) {
            model.conditions(kind).stream().map(ConditionNode::getExpression).forEach(conditions::add);
        }
        List<String> behaviors = new ArrayList<>();
        model.expectedBehaviors().stream().map(ExpectedBehaviorNode::getResponse).forEach(behaviors::add);
        return conflict(conditions).or(() -> conflict(behaviors));
    }

    private Optional<InputError> conflict(List<String> elements) {
        for (int i = 0; i < elements.size(); i++) {
            for (int j = i + 1; j < elements.size(); j++) {
                if (contradict(elements.get(i), elements.get(j))) {
                    String pair = "\"" + elements.get(i) + "\" and \"" + elements.get(j) + "\"";
                    return Optional.of(new InputError(ErrorCode.CONSISTENCY_WARNING, STAGE, pair,
                            "The requirement contains contradictory elements: " + pair + ".",
                            "Remove one of the two elements or write two separate requirements."));
                }
            }
        }
        return Optional.empty();
    }

    private boolean contradict(String first, String second) {
        String a = normalize(first);
        String b = normalize(second);
        boolean aNegative = a.contains(" not ");
        boolean bNegative = b.contains(" not ");
        String aPositive = a.replace(" not ", " ");
        String bPositive = b.replace(" not ", " ");
        if (aNegative != bNegative) {
            return aPositive.equals(bPositive);
        }
        for (String[] pair : OPPOSITES) {
            if (replaced(aPositive, pair[0], pair[1]).equals(bPositive)
                    || replaced(bPositive, pair[0], pair[1]).equals(aPositive)) {
                return true;
            }
        }
        return false;
    }

    /** Returns the text with the opposite word, or a text that equals nothing if the word is absent. */
    private String replaced(String text, String word, String opposite) {
        String key = " " + word + " ";
        return text.contains(key) ? text.replace(key, " " + opposite + " ") : "";
    }

    private String normalize(String text) {
        String t = " " + text.toLowerCase(Locale.ENGLISH).replaceAll("[^\\p{L}\\p{N} -]", "") + " ";
        return t.replaceAll("\\s+", " ").replaceAll(" (?:the|a|an|does|do) ", " ").replaceAll(" cannot ", " can not ")
                .replaceAll("\\s+", " ").replaceAll(" (?:it|its) ", " ");
    }
}
