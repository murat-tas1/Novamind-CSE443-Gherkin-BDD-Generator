package edu.cse443.gherkingen.app;

import edu.cse443.gherkingen.domain.GherkinFeature;
import edu.cse443.gherkingen.domain.ProcessingError;
import edu.cse443.gherkingen.domain.Requirement;
import edu.cse443.gherkingen.domain.RequirementNode;
import java.util.List;

/**
 * Result of processing one requirement. Immutable.
 *
 * @param requirement the requirement, or {@code null} if the text was refused before one was created
 * @param syntaxTree root of the syntax tree, or {@code null} on failure
 * @param feature the feature, or {@code null} on failure
 * @param gherkinText formatted feature, or "" on failure
 * @param errors errors and warnings
 * @param stageReached name of the last completed stage, or ""
 * @param completedStages names of all completed stages
 * @param millis processing time in milliseconds
 * @param notice message about a secondary problem such as an unavailable history, or ""
 */
public record GenerationResult(Requirement requirement, RequirementNode syntaxTree, GherkinFeature feature,
        String gherkinText, List<ProcessingError> errors, String stageReached, List<String> completedStages,
        long millis, String notice) {

    /** Copies the lists. */
    public GenerationResult {
        errors = List.copyOf(errors);
        completedStages = List.copyOf(completedStages);
    }

    /** Returns whether scenarios were generated. */
    public boolean isSuccess() {
        return feature != null;
    }
}
