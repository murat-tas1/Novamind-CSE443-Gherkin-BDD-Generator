package edu.cse443.gherkingen.pipeline;

import edu.cse443.gherkingen.domain.ErrorCode;
import edu.cse443.gherkingen.domain.InputError;
import edu.cse443.gherkingen.domain.Requirement;
import edu.cse443.gherkingen.domain.RequirementFormat;
import edu.cse443.gherkingen.parsing.FormatRegistry;
import java.util.List;
import java.util.Optional;

/** Stage 1: determines the format if necessary and checks its syntax (FR-6, FR-8, FR-19). */
public final class SyntaxValidationStage extends ProcessingStage {

    private static final int MAX_LENGTH = 10_000;

    private final FormatRegistry registry;

    /** Creates the stage. */
    public SyntaxValidationStage(FormatRegistry registry) {
        super("Syntax Validation");
        this.registry = registry;
    }

    @Override
    protected boolean process(ProcessingContext ctx) {
        Requirement requirement = ctx.getRequirement();
        String text = requirement.getRawText();
        if (text.isBlank()) {
            fail(ctx, new InputError(ErrorCode.EMPTY_REQUIREMENT, stageName, "(no text)",
                    "The requirement is empty.", "Enter requirement text."));
            return false;
        }
        if (text.length() > MAX_LENGTH) {
            fail(ctx, new InputError(ErrorCode.REQUIREMENT_TOO_LONG, stageName, text.substring(0, 60) + "…",
                    "The requirement has more than " + MAX_LENGTH + " characters.",
                    "Separate the requirements with blank lines."));
            return false;
        }
        Optional<RequirementFormat> format = Optional.ofNullable(requirement.getFormat())
                .or(() -> registry.detect(text));
        if (format.isEmpty()) {
            fail(ctx, new InputError(ErrorCode.UNSUPPORTED_FORMAT, stageName, text.trim(),
                    "The text follows neither the EARS patterns nor the user story template.",
                    "Write it as \"When <trigger>, the <system> shall <response>.\" or as \"As a <role>, I want "
                            + "<capability>, so that <benefit>.\""));
            return false;
        }
        ctx.setFormat(format.get());
        List<InputError> errors = registry.handlerFor(format.get()).checkSyntax(text);
        errors.forEach(e -> fail(ctx, e));
        return errors.isEmpty();
    }
}
