package edu.cse443.gherkingen.app;

import java.util.List;

/**
 * Results of an imported collection in file order (FR-47).
 *
 * @param sourceFile name of the imported file
 * @param results one result per processed requirement
 * @param total number of requirements in the file
 */
public record CollectionResult(String sourceFile, List<GenerationResult> results, int total) {

    /** Copies the list. */
    public CollectionResult {
        results = List.copyOf(results);
    }

    /** Returns the number of requirements with scenarios. */
    public int succeeded() {
        return (int) results.stream().filter(GenerationResult::isSuccess).count();
    }

    /** Returns the number of requirements with errors. */
    public int failed() {
        return results.size() - succeeded();
    }

    /** Returns the number of generated scenarios. */
    public int scenarioCount() {
        return results.stream().filter(GenerationResult::isSuccess).mapToInt(r -> r.feature().scenarios().size()).sum();
    }

    /** Returns whether the import was cancelled before all requirements were processed. */
    public boolean isPartial() {
        return results.size() < total;
    }
}
