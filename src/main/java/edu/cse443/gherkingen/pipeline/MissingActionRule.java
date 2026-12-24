package edu.cse443.gherkingen.pipeline;

import edu.cse443.gherkingen.domain.ErrorCode;
import edu.cse443.gherkingen.domain.InputError;
import edu.cse443.gherkingen.domain.RequirementModel;
import java.util.Optional;

/** Reports a requirement without an action (FR-21). */
public final class MissingActionRule implements ValidationRule {

    @Override
    public Optional<InputError> check(RequirementModel model) {
        if (!model.actions().isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(new InputError(ErrorCode.MISSING_ACTION, STAGE, model.sourceText().trim(),
                model.reasonFor(ErrorCode.MISSING_ACTION, "The requirement has no identifiable action."),
                model.correctionFor(ErrorCode.MISSING_ACTION, "State the action with a verb.")));
    }
}
