package edu.cse443.gherkingen.parsing;

import edu.cse443.gherkingen.domain.ActionNode;
import edu.cse443.gherkingen.domain.ActorNode;
import edu.cse443.gherkingen.domain.Clause;
import edu.cse443.gherkingen.domain.ClauseKind;
import edu.cse443.gherkingen.domain.ConditionKind;
import edu.cse443.gherkingen.domain.ConditionNode;
import edu.cse443.gherkingen.domain.EarsRequirement;
import edu.cse443.gherkingen.domain.EnglishGrammar;
import edu.cse443.gherkingen.domain.ErrorCode;
import edu.cse443.gherkingen.domain.ExpectedBehaviorNode;
import edu.cse443.gherkingen.domain.Requirement;
import edu.cse443.gherkingen.domain.RequirementModel;
import edu.cse443.gherkingen.domain.TextSpan;
import edu.cse443.gherkingen.domain.TriggerNode;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Adapts an {@link EarsRequirement} to the common model. */
public final class EarsRequirementAdapter implements FormatAdapter {

    private static final Set<String> NOT_AN_ACTION = Set.of("a", "an", "the", "to", "of", "in", "on", "at", "by",
            "for", "with", "from", "and", "or", "his", "her", "its", "their", "this", "these", "very", "every", "all");

    @Override
    public RequirementModel adapt(Requirement requirement) {
        return mapClauses((EarsRequirement) requirement);
    }

    private RequirementModel mapClauses(EarsRequirement r) {
        RequirementModel.Draft draft = RequirementModel.draft(r)
                .description("Derived from an EARS requirement (" + r.getPattern().displayName() + ")");
        addHints(r, draft);
        addActingPerson(r, draft);
        boolean hasTrigger = false;
        for (Clause clause : r.clauseList()) {
            switch (clause.kind()) {
                case SYSTEM:
                    addSystem(clause, draft);
                    break;
                case WHILE:
                    addConditions(clause, ConditionKind.STATE, draft);
                    break;
                case WHERE:
                    addConditions(clause, ConditionKind.FEATURE_OPTION, draft);
                    break;
                case IF:
                    addConditions(clause, ConditionKind.UNWANTED_CONDITION, draft);
                    break;
                case WHEN:
                    if (hasTrigger) {
                        addConditions(clause, ConditionKind.PRECONDITION, draft);
                    } else {
                        draft.add(new TriggerNode(draft.nextId(), clause.span(), clause.text()));
                        hasTrigger = true;
                    }
                    break;
                default:
                    addResponse(clause, draft);
                    break;
            }
        }
        if (!hasTrigger) {
            // In the unwanted-behavior pattern the condition itself is the event that starts the behavior.
            r.clauseList().stream().filter(c -> c.kind() == ClauseKind.IF).findFirst().ifPresent(c ->
                    draft.add(new TriggerNode(draft.nextId(), c.span(), c.text())));
        }
        return draft.build();
    }

    private void addActingPerson(EarsRequirement r, RequirementModel.Draft draft) {
        for (Clause clause : r.clauseList()) {
            if (clause.kind() == ClauseKind.SYSTEM || clause.kind() == ClauseKind.RESPONSE) {
                continue;
            }
            String subject = EnglishGrammar.subjectOf(clause.text());
            if (EnglishGrammar.isPerson(subject)) {
                String name = subject.replaceFirst("(?i)^(a|an|the|any|each|every)\\s+", "");
                int start = clause.span().start() + clause.text().indexOf(name);
                draft.add(new ActorNode(draft.nextId(), new TextSpan(start, start + name.length()), name, false));
                return;
            }
        }
    }

    private void addSystem(Clause clause, RequirementModel.Draft draft) {
        String name = clause.text().equalsIgnoreCase("the") ? "" : EnglishGrammar.withoutArticle(clause.text());
        if (!name.isEmpty()) {
            draft.add(new ActorNode(draft.nextId(), clause.span(), name, true));
        }
    }

    private void addConditions(Clause clause, ConditionKind kind, RequirementModel.Draft draft) {
        for (ResponseParser.Part part : ResponseParser.clauses(clause.text(), clause.span())) {
            draft.add(new ConditionNode(draft.nextId(), part.span(), part.text(), kind));
        }
    }

    private void addResponse(Clause clause, RequirementModel.Draft draft) {
        if (clause.text().isBlank()) {
            return;
        }
        for (ResponseParser.Part part : ResponseParser.behaviors(clause.text(), clause.span())) {
            ResponseParser.Part constraint = ResponseParser.constraint(part);
            ResponseParser.Part behavior = ResponseParser.withoutConstraint(part);
            addAction(behavior, draft);
            draft.add(new ExpectedBehaviorNode(draft.nextId(), behavior.span(), normalizeVerb(behavior.text())));
            if (constraint != null) {
                draft.add(new ConditionNode(draft.nextId(), constraint.span(), constraint.text(),
                        ConditionKind.CONSTRAINT));
            }
        }
    }

    private void addAction(ResponseParser.Part behavior, RequirementModel.Draft draft) {
        String[] words = EnglishGrammar.split(behavior.text());
        int i = ResponseParser.verbIndex(words);
        if (i >= words.length) {
            return;
        }
        String verb = ResponseParser.clean(words[i]).toLowerCase(Locale.ENGLISH);
        if (verb.isEmpty() || NOT_AN_ACTION.contains(verb) || !Character.isLetter(verb.charAt(0))
                || verb.equals("be") && i + 1 == words.length) {
            return;
        }
        String base = EnglishGrammar.baseOfThirdPerson(verb);
        String object = String.join(" ", List.of(words).subList(i + 1, words.length));
        draft.add(new ActionNode(draft.nextId(), behavior.span(),
                !EnglishGrammar.isVerb(verb) && base != null ? base : verb, object));
    }

    /** Corrects "shall displays" to "shall display". */
    private String normalizeVerb(String response) {
        Matcher first = Pattern.compile("^[\\p{L}]+").matcher(response);
        if (first.find() && !EnglishGrammar.isVerb(first.group())) {
            String base = EnglishGrammar.baseOfThirdPerson(first.group());
            if (base != null) {
                return base + response.substring(first.end());
            }
        }
        return response;
    }

    private void addHints(EarsRequirement r, RequirementModel.Draft draft) {
        String text = r.getRawText().trim();
        Matcher shall = Pattern.compile("\\bshall\\b", Pattern.CASE_INSENSITIVE).matcher(text);
        shall.find();
        String before = text.substring(0, shall.start()).trim();
        String response = text.substring(shall.end()).trim();
        String pattern = EnglishGrammar.withIndefiniteArticle(r.getPattern().displayName());
        String conditions = before.isEmpty() || before.endsWith(",") || before.endsWith("then") ? before
                : before.replaceFirst("(?i)\\bthe$", "").trim();
        draft.hint(ErrorCode.INCOMPLETE_EXPECTED_BEHAVIOR,
                EnglishGrammar.capitalize(pattern) + " EARS requirement must state the system response after \"shall\".",
                "Add the expected response, e.g. \"" + before + " shall store the document.\"");
        draft.hint(ErrorCode.MISSING_ACTOR,
                "The requirement does not say which system shall respond.",
                "Name the system before \"shall\", e.g. \""
                        + EnglishGrammar.capitalize(EnglishGrammar.joinAll(conditions, "the system shall", response))
                        + "\"");
        draft.hint(ErrorCode.MISSING_ACTION,
                "The words after \"shall\" do not name an action of the system.",
                "Start the response with a verb, e.g. \"" + before + " shall display the result.\"");
    }
}
