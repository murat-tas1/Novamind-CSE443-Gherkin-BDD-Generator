package edu.cse443.gherkingen.output;

import edu.cse443.gherkingen.domain.ErrorCode;
import edu.cse443.gherkingen.domain.GenerationError;
import edu.cse443.gherkingen.domain.GherkinFeature;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.logging.Logger;

/** Verifies and writes feature files (FR-39, FR-40, NFR-8). */
public final class FeatureExporter {

    private static final Logger LOG = Logger.getLogger(FeatureExporter.class.getName());

    private final ScenarioFormatter formatter;
    private final GherkinOutputVerifier verifier;
    private final FileNameSanitizer sanitizer;

    /** Creates an exporter. */
    public FeatureExporter(ScenarioFormatter formatter, GherkinOutputVerifier verifier, FileNameSanitizer sanitizer) {
        this.formatter = formatter;
        this.verifier = verifier;
        this.sanitizer = sanitizer;
    }

    /** Returns the file name proposed for {@code feature}. */
    public String proposedFileName(GherkinFeature feature) {
        return sanitizer.toFileName(feature.name()) + formatter.fileExtension();
    }

    /**
     * Writes one feature; an existing file is replaced.
     *
     * @return the written file, with the extension added if it was missing
     * @throws GenerationError if the text is not valid Gherkin
     * @throws IOException if the file cannot be written
     */
    public Path export(GherkinFeature feature, Path target) throws IOException {
        String text = formatter.format(feature);
        List<String> problems = verifier.verify(text);
        if (!problems.isEmpty()) {
            LOG.severe("The Gherkin parser rejected the feature of " + feature.sourceRequirementId());
            throw new GenerationError(ErrorCode.INVALID_OUTPUT, "Export", feature.name(),
                    "The generated text is not valid Gherkin, so no file was written.",
                    "Rephrase the requirement and generate the scenarios again.", null);
        }
        Path file = target.getFileName().toString().toLowerCase(Locale.ENGLISH).endsWith(formatter.fileExtension())
                ? target : target.resolveSibling(target.getFileName() + formatter.fileExtension());
        AtomicFileWriter.write(file, text);
        return file;
    }

    /**
     * Writes every feature to its own new file in {@code folder}. Existing files are kept; a number is added
     * to the name instead.
     */
    public List<Path> exportAll(List<GherkinFeature> features, Path folder) throws IOException {
        List<Path> written = new ArrayList<>();
        Set<String> used = new HashSet<>();
        for (GherkinFeature feature : features) {
            String base = sanitizer.toFileName(feature.name());
            String name = base;
            for (int n = 2; used.contains(name) || Files.exists(folder.resolve(name + formatter.fileExtension())); n++) {
                name = base + "_" + n;
            }
            used.add(name);
            written.add(export(feature, folder.resolve(name + formatter.fileExtension())));
        }
        return written;
    }
}
