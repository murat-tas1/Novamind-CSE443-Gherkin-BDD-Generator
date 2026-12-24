package edu.cse443.gherkingen.app;

import edu.cse443.gherkingen.domain.EarsRequirement;
import edu.cse443.gherkingen.domain.ErrorCode;
import edu.cse443.gherkingen.domain.FormatChoice;
import edu.cse443.gherkingen.domain.GenerationError;
import edu.cse443.gherkingen.domain.GenerationOptions;
import edu.cse443.gherkingen.domain.GenerationRecord;
import edu.cse443.gherkingen.domain.GherkinFeature;
import edu.cse443.gherkingen.domain.InputError;
import edu.cse443.gherkingen.domain.ProcessingError;
import edu.cse443.gherkingen.domain.Requirement;
import edu.cse443.gherkingen.domain.RequirementSet;
import edu.cse443.gherkingen.domain.RequirementStatus;
import edu.cse443.gherkingen.input.RequirementSource;
import edu.cse443.gherkingen.output.FeatureExporter;
import edu.cse443.gherkingen.output.ScenarioFormatter;
import edu.cse443.gherkingen.output.TraceReportExporter;
import edu.cse443.gherkingen.parsing.FormatRegistry;
import edu.cse443.gherkingen.pipeline.PipelineFactory;
import edu.cse443.gherkingen.pipeline.ProcessingContext;
import java.io.IOException;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.function.BooleanSupplier;
import java.util.logging.Level;
import java.util.logging.Logger;
import javafx.concurrent.Task;

/** Implements the generation use cases with the subsystems of the lower layers. */
public final class DefaultGenerationService implements GenerationService {

    private static final Logger LOG = Logger.getLogger(DefaultGenerationService.class.getName());

    private final FormatRegistry registry;
    private final PipelineFactory pipelineFactory;
    private final RequirementSource source;
    private final ScenarioFormatter formatter;
    private final FeatureExporter exporter;
    private final TraceReportExporter traceExporter;
    private final DefaultHistoryService history;
    private final BackgroundRunner runner;
    private final Map<GherkinFeature, Requirement> origins = Collections.synchronizedMap(new WeakHashMap<>());

    /** Creates the service. */
    public DefaultGenerationService(FormatRegistry registry, PipelineFactory pipelineFactory, RequirementSource source,
            ScenarioFormatter formatter, FeatureExporter exporter, TraceReportExporter traceExporter,
            DefaultHistoryService history, BackgroundRunner runner) {
        this.registry = registry;
        this.pipelineFactory = pipelineFactory;
        this.source = source;
        this.formatter = formatter;
        this.exporter = exporter;
        this.traceExporter = traceExporter;
        this.history = history;
        this.runner = runner;
    }

    @Override
    public List<FormatChoice> formatChoices() {
        List<FormatChoice> choices = new ArrayList<>(List.of(FormatChoice.AUTO_DETECT));
        registry.supportedFormats().forEach(f -> choices.add(FormatChoice.of(f)));
        return choices;
    }

    @Override
    public List<String> stageNames() {
        return pipelineFactory.createGenerationPipeline().stageNames();
    }

    @Override
    public ValidationResult validate(String text, FormatChoice format) {
        try {
            ProcessingContext ctx = pipelineFactory.createValidationPipeline()
                    .process(source.create(text, format), GenerationOptions.defaults());
            return new ValidationResult(ctx.getRequirement(), ctx.getErrors(), ctx.getCompletedStages());
        } catch (InputError e) {
            return new ValidationResult(null, List.of(e), List.of());
        }
    }

    @Override
    public GenerationResult generate(String text, FormatChoice format, GenerationOptions options) {
        try {
            return process(source.create(text, format), options, null);
        } catch (InputError e) {
            return new GenerationResult(null, null, null, "", List.of(e), "", List.of(), 0, "");
        }
    }

    private GenerationResult process(Requirement requirement, GenerationOptions options, RequirementSet set) {
        long start = System.nanoTime();
        try {
            ProcessingContext ctx = pipelineFactory.createGenerationPipeline().process(requirement, options);
            List<String> stages = ctx.getCompletedStages();
            String reached = stages.isEmpty() ? "" : stages.get(stages.size() - 1);
            if (ctx.getFeature() == null) {
                return new GenerationResult(ctx.getRequirement(), null, null, "", ctx.getErrors(), reached, stages,
                        millisSince(start), "");
            }
            GherkinFeature feature = ctx.getFeature();
            String text = formatter.format(feature);
            origins.put(feature, ctx.getRequirement());
            String notice = history.isEnabled() ? history.record(recordOf(ctx, text, set)) : "";
            return new GenerationResult(ctx.getRequirement(), ctx.getModel().root(), feature, text, ctx.getErrors(),
                    reached, stages, millisSince(start), notice);
        } catch (RuntimeException e) {
            LOG.log(Level.SEVERE, "Unexpected fault while processing " + requirement.getId(), e);
            ProcessingError error = new GenerationError(ErrorCode.INTERNAL_FAULT, "Scenario Construction",
                    requirement.getRawText(), "The scenarios could not be completed because of an internal fault.",
                    "Your text was kept. Report the problem to the development team.", e);
            return new GenerationResult(requirement, null, null, "", List.of(error), "", List.of(),
                    millisSince(start), "");
        }
    }

    private long millisSince(long start) {
        return (System.nanoTime() - start) / 1_000_000;
    }

    private GenerationRecord recordOf(ProcessingContext ctx, String gherkinText, RequirementSet set) {
        Requirement r = ctx.getRequirement();
        return new GenerationRecord(UUID.randomUUID().toString(), Instant.now(), r.getId(), r.getRawText(),
                r.getFormat(), r instanceof EarsRequirement ? ((EarsRequirement) r).getPattern() : null,
                r.getSubmittedAt(), ctx.getOptions(), ctx.getModel().root(), List.of(ctx.getFeature()), gherkinText,
                ctx.getErrors(), set == null ? null : set.getSetId(), set == null ? null : set.getSourceFile());
    }

    @Override
    public Task<GenerationResult> generateAsync(String text, FormatChoice format, GenerationOptions options) {
        return runner.run(() -> generate(text, format, options));
    }

    @Override
    public CollectionTask importCollection(Path file, GenerationOptions options) {
        return runner.submit(new CollectionTask((progress, stopped) -> process(file, options, progress, stopped)));
    }

    /** Processes a collection; a failing requirement does not stop the others (FR-46, FR-52). */
    CollectionResult process(Path file, GenerationOptions options, CollectionTask.Progress progress,
            BooleanSupplier stopped) {
        RequirementSet set = source.readCollection(file);
        List<GenerationResult> results = new ArrayList<>();
        int total = set.requirements().size();
        progress.update(0, total);
        for (Requirement requirement : set.requirements()) {
            if (stopped.getAsBoolean()) {
                break;
            }
            results.add(process(requirement, options, set));
            progress.update(results.size(), total);
        }
        return new CollectionResult(set.getSourceFile(), results, total);
    }

    @Override
    public String proposedFileName(GherkinFeature feature) {
        return exporter.proposedFileName(feature);
    }

    @Override
    public Path export(GherkinFeature feature, Path target) throws IOException {
        Path file = exporter.export(feature, target);
        markExported(feature);
        return file;
    }

    @Override
    public List<Path> exportAll(List<GherkinFeature> features, Path folder) throws IOException {
        List<Path> files = exporter.exportAll(features, folder);
        features.forEach(this::markExported);
        return files;
    }

    private void markExported(GherkinFeature feature) {
        Requirement origin = origins.get(feature);
        if (origin != null && origin.getStatus().canChangeTo(RequirementStatus.EXPORTED)) {
            origin.transitionTo(RequirementStatus.EXPORTED);
        }
    }

    @Override
    public Path exportTrace(GherkinFeature feature, Path target) throws IOException {
        return traceExporter.exportCsv(feature, target);
    }
}
