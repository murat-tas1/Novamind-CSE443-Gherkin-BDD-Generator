package edu.cse443.gherkingen.pipeline;

import edu.cse443.gherkingen.domain.ErrorCode;
import edu.cse443.gherkingen.domain.InputError;
import edu.cse443.gherkingen.domain.RequirementModel;
import java.util.Optional;

/** Reports a requirement that states neither an expected behavior nor an outcome (FR-22). */
public final class MissingBehaviorRule implements ValidationRule {

    @Override
    public Optional<InputError> check(RequirementModel model) {
        if (!model.expectedBehaviors().isEmpty() || model.outcome() != null) {
            return Optional.empty();
        }
        String text = model.sourceText().trim();
        int comma = text.lastIndexOf(',');
        String tail = comma < 0 ? text : text.substring(comma + 1).trim();
        return Optional.of(new InputError(ErrorCode.INCOMPLETE_EXPECTED_BEHAVIOR, STAGE, tail,
                model.reasonFor(ErrorCode.INCOMPLETE_EXPECTED_BEHAVIOR,
                        "The requirement does not state an expected behavior."),
                model.correctionFor(ErrorCode.INCOMPLETE_EXPECTED_BEHAVIOR, "Add the expected behavior.")));
    }
}
