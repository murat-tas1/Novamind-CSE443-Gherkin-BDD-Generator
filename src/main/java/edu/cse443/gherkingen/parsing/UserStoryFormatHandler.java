package edu.cse443.gherkingen.parsing;

import edu.cse443.gherkingen.domain.ErrorCode;
import edu.cse443.gherkingen.domain.InputError;
import edu.cse443.gherkingen.domain.Requirement;
import edu.cse443.gherkingen.domain.RequirementFormat;
import edu.cse443.gherkingen.domain.TextSpan;
import edu.cse443.gherkingen.domain.UserStory;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Handles requirements of the form "As a role, I want capability, so that benefit" (FR-4). */
public final class UserStoryFormatHandler implements FormatHandler {

    private static final String STAGE = "Syntax Validation";
    private static final int FLAGS = Pattern.CASE_INSENSITIVE | Pattern.DOTALL;
    private static final String WANT_PHRASE = "\\bI(?:\\s+want|\\s+would\\s+like|['’]d\\s+like|\\s+need)\\b";
    private static final Pattern START = Pattern.compile("^\\s*as\\s+(?:an?|the)\\b", FLAGS);
    private static final Pattern WANT = Pattern.compile(WANT_PHRASE, FLAGS);

    /** Every part may be empty, so that the structural validation can name what is missing. */
    private final Pattern template = Pattern.compile("^\\s*as\\s+(?:an?|the)\\b\\s*(.*?)\\s*,?\\s*"
            + WANT_PHRASE + "\\s*(.*?)\\s*"
            + "(?:,?\\s*\\bso\\s+that\\b\\s*(.*?)\\s*)?[.!]?\\s*$", FLAGS);
    private final FormatAdapter adapter = new UserStoryAdapter();

    @Override
    public RequirementFormat format() {
        return RequirementFormat.USER_STORY;
    }

    @Override
    public boolean matches(String text) {
        return START.matcher(text).find();
    }

    @Override
    public List<InputError> checkSyntax(String text) {
        if (!START.matcher(text).find()) {
            return List.of(error(text.trim(), "A user story must start with the role: \"As a …\".",
                    "Begin with the role, e.g. \"As a registered user, I want to …, so that …\""));
        }
        Matcher want = WANT.matcher(text);
        if (!want.find()) {
            return List.of(error(text.trim(), "The user story does not contain \"I want\".",
                    "State the capability after the role, e.g. \"" + roleOf(text)
                            + ", I want to search for a product, so that I can find it quickly.\""));
        }
        if (want.find()) {
            return List.of(error(text.substring(want.start()).trim(),
                    "The text contains \"I want\" more than once, so it states more than one user story.",
                    "Write each user story separately."));
        }
        return List.of();
    }

    private String roleOf(String text) {
        String first = text.trim().split("[,.]")[0].trim();
        return first.split("\\s+").length > 6 || first.split("\\s+").length < 3 ? "As a user" : first;
    }

    @Override
    public Requirement parse(Requirement requirement, List<Token> tokens) {
        Matcher m = template.matcher(requirement.getRawText());
        if (!m.matches()) {
            throw new IllegalStateException("The text does not follow the user story template");
        }
        return new UserStory(requirement, span(m, 1), span(m, 2), span(m, 3));
    }

    private TextSpan span(Matcher m, int group) {
        return m.start(group) < 0 ? new TextSpan(0, 0) : new TextSpan(m.start(group), m.end(group));
    }

    private InputError error(String input, String reason, String action) {
        return new InputError(ErrorCode.SYNTAX_ERROR, STAGE, input, reason, action);
    }

    @Override
    public FormatAdapter adapter() {
        return adapter;
    }
}
