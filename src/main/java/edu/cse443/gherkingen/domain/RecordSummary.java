package edu.cse443.gherkingen.domain;

import java.time.Instant;

/**
 * One row of the history list.
 *
 * @param recordId identifier of the record
 * @param generatedAt time of generation
 * @param requirementId identifier of the requirement
 * @param requirementText the requirement as entered
 * @param formatName display name of the format
 * @param featureName name of the first feature
 * @param scenarioCount number of scenarios
 * @param collectionName file name of the imported collection or {@code null}
 */
public record RecordSummary(String recordId, Instant generatedAt, String requirementId,
        String requirementText, String formatName, String featureName, int scenarioCount,
        String collectionName) {
}
