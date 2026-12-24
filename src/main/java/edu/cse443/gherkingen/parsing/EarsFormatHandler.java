package edu.cse443.gherkingen.parsing;

import edu.cse443.gherkingen.domain.Clause;
import edu.cse443.gherkingen.domain.ClauseKind;
import edu.cse443.gherkingen.domain.EarsRequirement;
import edu.cse443.gherkingen.domain.ErrorCode;
import edu.cse443.gherkingen.domain.InputError;
import edu.cse443.gherkingen.domain.Requirement;
import edu.cse443.gherkingen.domain.RequirementFormat;
import edu.cse443.gherkingen.domain.TextSpan;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Handles requirements written in the six EARS patterns (FR-3). */
public final class EarsFormatHandler implements FormatHandler {

    private static final String STAGE = "Syntax Validation";
    private static final Pattern SHALL = Pattern.compile("\\bshall\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern START = Pattern.compile("^\\s*(when|while|where|if)\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern WEAK_MODAL =
            Pattern.compile("\\b(should|must|will|has to|needs to)\\b", Pattern.CASE_INSENSITIVE);

    private final EarsPatternMatcher matcher;
    private final Tokenizer tokenizer = new Tokenizer();
    private final FormatAdapter adapter = new EarsRequirementAdapter();

    /** Creates the handler. */
    public EarsFormatHandler() {
        this(new EarsPatternMatcher());
    }

    EarsFormatHandler(EarsPatternMatcher matcher) {
        this.matcher = matcher;
    }

    @Override
    public RequirementFormat format() {
        return RequirementFormat.EARS;
    }

    @Override
    public boolean matches(String text) {
        return SHALL.matcher(text).find() || START.matcher(text).find();
    }

    @Override
    public List<InputError> checkSyntax(String text) {
        List<InputError> errors = new ArrayList<>();
        List<Token> tokens = tokenizer.tokenize(text);
        int shall = EarsPatternMatcher.indexOf(tokens, "shall", 0);
        if (shall < 0) {
            errors.add(missingShall(text));
            return errors;
        }
        checkConditions(text, tokens, shall, errors);
        int second = EarsPatternMatcher.indexOf(tokens, "shall", shall + 1);
        if (errors.isEmpty() && second >= 0) {
            errors.add(error(text.substring(tokens.get(shall).start()).trim(),
                    "The text contains the word \"shall\" more than once, so it states more than one requirement.",
                    "Write each requirement separately. Join several responses of one requirement with \"and\", for "
                            + "example \"the system shall lock the account and notify the user.\""));
        }
        return errors;
    }

    private void checkConditions(String text, List<Token> tokens, int shall, List<InputError> errors) {
        int start = 0;
        if (EarsPatternMatcher.conditionKind(tokens.get(0)) == null) {
            return;
        }
        String keyword = tokens.get(0).text();
        List<EarsPatternMatcher.Segment> segments = matcher.segments(tokens);
        boolean separated = tokens.subList(start, shall).stream().anyMatch(t -> t.is(",") || t.is("then"));
        String beforeShall = text.substring(tokens.get(0).start(), tokens.get(shall).end());
        if (!separated) {
            errors.add(error(beforeShall,
                    "The \"" + keyword + "\" clause is not separated from the system response.",
                    "Put a comma after the clause, for example \"" + insertComma(beforeShall) + " …\""));
            return;
        }
        for (EarsPatternMatcher.Segment segment : segments) {
            boolean condition = segment.kind() != ClauseKind.SYSTEM && segment.kind() != ClauseKind.RESPONSE;
            if (condition && segment.tokens().isEmpty()) {
                errors.add(error(beforeShall,
                        "There is no text after \"" + segment.kind().keyword() + "\".",
                        "Describe the condition, for example \"" + example(segment.kind())
                                + ", the system shall …\""));
            }
        }
    }

    private InputError missingShall(String text) {
        Matcher modal = WEAK_MODAL.matcher(text);
        String action = modal.find()
                ? "Replace \"" + modal.group() + "\" with \"shall\": \"" + modal.replaceFirst("shall").trim() + "\""
                : "State the response with \"shall\", for example \"When the user clicks Save, the system shall "
                        + "store the document.\"";
        return error(text.trim(), "An EARS requirement must state the system response with the word \"shall\".", action);
    }

    private String insertComma(String text) {
        Matcher m = Pattern.compile("\\s+(the\\s+[\\w-]+(?:\\s+[\\w-]+)?\\s+shall)$", Pattern.CASE_INSENSITIVE)
                .matcher(text);
        return m.find() ? text.substring(0, m.start()) + ", " + m.group(1) : text;
    }

    private String example(ClauseKind kind) {
        switch (kind) {
            case WHILE:
                return "While the user is logged in";
            case WHERE:
                return "Where two-factor authentication is enabled";
            case IF:
                return "If the payment is declined";
            default:
                return "When the user clicks Save";
        }
    }

    private InputError error(String input, String reason, String action) {
        return new InputError(ErrorCode.SYNTAX_ERROR, STAGE, input, reason, action);
    }

    @Override
    public Requirement parse(Requirement requirement, List<Token> tokens) {
        List<Clause> clauses = new ArrayList<>();
        for (EarsPatternMatcher.Segment segment : matcher.segments(tokens)) {
            TextSpan span = segment.tokens().isEmpty() ? new TextSpan(0, 0)
                    : new TextSpan(segment.tokens().get(0).start(),
                            segment.tokens().get(segment.tokens().size() - 1).end());
            clauses.add(new Clause(segment.kind(), span.in(requirement.getRawText()), span));
        }
        return new EarsRequirement(requirement, matcher.match(tokens), clauses);
    }

    @Override
    public FormatAdapter adapter() {
        return adapter;
    }
}
