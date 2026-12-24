package edu.cse443.gherkingen.app;

import edu.cse443.gherkingen.domain.ProcessingError;
import edu.cse443.gherkingen.domain.Requirement;
import java.util.List;

/**
 * Result of validating a requirement without generating scenarios (FR-24).
 *
 * @param requirement the requirement, or {@code null} if the text was refused before one was created
 * @param errors errors and warnings
 * @param completedStages names of the completed stages
 */
public record ValidationResult(Requirement requirement, List<ProcessingError> errors, List<String> completedStages) {

    /** Copies the lists. */
    public ValidationResult {
        errors = List.copyOf(errors);
        completedStages = List.copyOf(completedStages);
    }

    /** Returns whether there is no error; warnings are allowed. */
    public boolean isValid() {
        return errors.stream().allMatch(ProcessingError::isWarning);
    }
}
