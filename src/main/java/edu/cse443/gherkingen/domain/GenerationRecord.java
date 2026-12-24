package edu.cse443.gherkingen.domain;

import java.time.Instant;
import java.util.List;

/**
 * A stored history entry (FR-48).
 *
 * @param recordId unique identifier
 * @param generatedAt time of generation
 * @param requirementId identifier of the requirement
 * @param requirementText the requirement as entered
 * @param format format of the requirement
 * @param earsPattern EARS pattern or {@code null}
 * @param submittedAt time of submission
 * @param options generation options in effect
 * @param syntaxTree root of the syntax tree
 * @param features generated features
 * @param gherkinText formatted Gherkin
 * @param warnings warnings reported during processing
 * @param collectionId identifier of the imported collection or {@code null}
 * @param collectionName file name of the imported collection or {@code null}
 */
public record GenerationRecord(String recordId, Instant generatedAt, String requirementId,
        String requirementText, RequirementFormat format, EarsPattern earsPattern, Instant submittedAt,
        GenerationOptions options, RequirementNode syntaxTree, List<GherkinFeature> features,
        String gherkinText, List<ProcessingError> warnings, String collectionId, String collectionName) {

    /** Copies the lists. */
    public GenerationRecord {
        features = List.copyOf(features);
        warnings = List.copyOf(warnings);
    }
}
