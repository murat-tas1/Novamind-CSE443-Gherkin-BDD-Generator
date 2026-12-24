package edu.cse443.gherkingen.pipeline;

import edu.cse443.gherkingen.domain.ErrorCode;
import edu.cse443.gherkingen.domain.InputError;
import edu.cse443.gherkingen.domain.RequirementModel;
import java.util.Optional;

/** Reports a requirement without a responsible actor (FR-20). */
public final class MissingActorRule implements ValidationRule {

    @Override
    public Optional<InputError> check(RequirementModel model) {
        // A model with expected behaviors needs the system that shows them, not only the acting person.
        boolean responderMissing = !model.expectedBehaviors().isEmpty() && model.system() == null;
        if (model.actor() != null && !responderMissing) {
            return Optional.empty();
        }
        return Optional.of(new InputError(ErrorCode.MISSING_ACTOR, STAGE, model.sourceText().trim(),
                model.reasonFor(ErrorCode.MISSING_ACTOR, "The requirement has no identifiable actor."),
                model.correctionFor(ErrorCode.MISSING_ACTOR, "Name the person or system that acts.")));
    }
}
