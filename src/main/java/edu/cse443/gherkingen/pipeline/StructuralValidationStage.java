package edu.cse443.gherkingen.pipeline;

import edu.cse443.gherkingen.domain.InputError;
import edu.cse443.gherkingen.domain.RequirementModel;
import edu.cse443.gherkingen.domain.RequirementStatus;
import edu.cse443.gherkingen.parsing.FormatHandler;
import edu.cse443.gherkingen.parsing.FormatRegistry;
import java.util.List;
import java.util.Optional;

/** Stage 3: parses and adapts the requirement and applies the validation rules (FR-12, FR-20 to FR-23). */
public final class StructuralValidationStage extends ProcessingStage {

    private final FormatRegistry registry;
    private final List<ValidationRule> rules;

    /** Creates the stage with an ordered list of rules. */
    public StructuralValidationStage(FormatRegistry registry, List<ValidationRule> rules) {
        super("Structural Validation");
        this.registry = registry;
        this.rules = List.copyOf(rules);
    }

    @Override
    protected boolean process(ProcessingContext ctx) {
        FormatHandler handler = registry.handlerFor(ctx.getFormat());
        ctx.setRequirement(handler.parse(ctx.getRequirement(), ctx.getTokens()));
        RequirementModel model = handler.adapter().adapt(ctx.getRequirement());
        for (ValidationRule rule : rules) {
            Optional<InputError> finding = rule.check(model);
            if (finding.isPresent()) {
                if (finding.get().isWarning()) {
                    ctx.addError(finding.get());
                } else {
                    fail(ctx, finding.get());
                    return false;
                }
            }
        }
        ctx.setModel(model);
        ctx.getRequirement().transitionTo(RequirementStatus.VALIDATED);
        return true;
    }
}
