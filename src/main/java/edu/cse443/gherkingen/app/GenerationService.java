package edu.cse443.gherkingen.app;

import edu.cse443.gherkingen.domain.FormatChoice;
import edu.cse443.gherkingen.domain.GenerationOptions;
import edu.cse443.gherkingen.domain.GherkinFeature;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import javafx.concurrent.Task;

/** Facade for validating, generating, importing and exporting. */
public interface GenerationService {

    /** Returns the format choices for the editor, starting with automatic detection (FR-5). */
    List<FormatChoice> formatChoices();

    /** Returns the names of the five processing stages in order. */
    List<String> stageNames();

    /** Checks a requirement without generating scenarios (UC-3). */
    ValidationResult validate(String text, FormatChoice format);

    /** Processes a requirement and stores the result in the history (UC-4). */
    GenerationResult generate(String text, FormatChoice format, GenerationOptions options);

    /** Like {@link #generate}, but on the background thread. */
    Task<GenerationResult> generateAsync(String text, FormatChoice format, GenerationOptions options);

    /**
     * Processes all requirements of a file on the background thread (UC-2). The task reports progress; it
     * fails with an InputError if the file is unusable. {@link CollectionTask#stop()} ends it early.
     */
    CollectionTask importCollection(Path file, GenerationOptions options);

    /** Returns the file name proposed for a feature. */
    String proposedFileName(GherkinFeature feature);

    /** Writes one feature file (FR-39). */
    Path export(GherkinFeature feature, Path target) throws IOException;

    /** Writes one new file per feature (FR-40). */
    List<Path> exportAll(List<GherkinFeature> features, Path folder) throws IOException;

    /** Writes the trace report of a feature as CSV (FR-42). */
    Path exportTrace(GherkinFeature feature, Path target) throws IOException;
}
