package edu.cse443.gherkingen.pipeline;

import edu.cse443.gherkingen.domain.InputError;
import edu.cse443.gherkingen.domain.RequirementModel;
import java.util.Optional;

/** One independent check of the structure of a requirement. New checks are added as new classes. */
@FunctionalInterface
public interface ValidationRule {

    /** Name of the stage that applies the rules. */
    String STAGE = "Structural Validation";

    /** Returns the defect found in {@code model}, if any. */
    Optional<InputError> check(RequirementModel model);
}
