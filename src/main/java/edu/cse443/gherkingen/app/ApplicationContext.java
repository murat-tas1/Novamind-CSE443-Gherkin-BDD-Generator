package edu.cse443.gherkingen.app;

import edu.cse443.gherkingen.generation.ScenarioGenerator;
import edu.cse443.gherkingen.input.IdGenerator;
import edu.cse443.gherkingen.input.RequirementSplitter;
import edu.cse443.gherkingen.input.TextRequirementSource;
import edu.cse443.gherkingen.output.FeatureExporter;
import edu.cse443.gherkingen.output.FileNameSanitizer;
import edu.cse443.gherkingen.output.GherkinOutputVerifier;
import edu.cse443.gherkingen.output.GherkinTextFormatter;
import edu.cse443.gherkingen.output.ScenarioFormatter;
import edu.cse443.gherkingen.output.TraceReportExporter;
import edu.cse443.gherkingen.parsing.EarsFormatHandler;
import edu.cse443.gherkingen.parsing.FormatRegistry;
import edu.cse443.gherkingen.parsing.UserStoryFormatHandler;
import edu.cse443.gherkingen.persistence.DatabaseManager;
import edu.cse443.gherkingen.persistence.HistoryRepository;
import edu.cse443.gherkingen.persistence.RecordMapper;
import edu.cse443.gherkingen.persistence.SettingsStore;
import edu.cse443.gherkingen.persistence.SqliteHistoryRepository;
import edu.cse443.gherkingen.pipeline.PipelineFactory;
import java.nio.file.Path;

/** Composition root: the single place where the concrete objects are created and connected. */
public final class ApplicationContext {

    private final Path home;
    private final LoggingConfigurator logging = new LoggingConfigurator();
    private final IdGenerator ids = new IdGenerator();
    private final BackgroundRunner runner = new BackgroundRunner();
    private DefaultHistoryService historyService;
    private OptionsService optionsService;
    private GenerationService generationService;
    private String startupNotice = "";

    /** Creates a context that keeps its data in {@code ~/.gherkingen}. */
    public ApplicationContext() {
        this(Path.of(System.getProperty("gherkingen.home",
                Path.of(System.getProperty("user.home"), ".gherkingen").toString())));
    }

    /** Creates a context that keeps its data in {@code home}. */
    public ApplicationContext(Path home) {
        this.home = home;
    }

    /** Loads settings, opens the history and creates the services. */
    public void start() {
        logging.start(home.resolve("logs"));
        historyService = new DefaultHistoryService(this::openHistory);
        optionsService = new DefaultOptionsService(new SettingsStore(home.resolve("settings.properties")),
                this::switchHistory);
        if (optionsService.getSettings().historyEnabled() && !switchHistory(true)) {
            startupNotice = "The history is unavailable. Generation works, but results are not stored.";
        }

        FormatRegistry registry = new FormatRegistry();
        registry.register(new UserStoryFormatHandler());
        registry.register(new EarsFormatHandler());

        ScenarioFormatter formatter = new GherkinTextFormatter();
        generationService = new DefaultGenerationService(registry,
                new PipelineFactory(registry, ScenarioGenerator.standard()),
                new TextRequirementSource(new RequirementSplitter(), ids), formatter,
                new FeatureExporter(formatter, new GherkinOutputVerifier(), new FileNameSanitizer()),
                new TraceReportExporter(), historyService, runner);
    }

    private HistoryRepository openHistory() {
        DatabaseManager db = new DatabaseManager(home.resolve("history.db"));
        db.open();
        if (db.wasRecovered()) {
            startupNotice = "The history was damaged. It was kept as history.db.bak and a new history was started.";
        }
        return new SqliteHistoryRepository(db, new RecordMapper());
    }

    private boolean switchHistory(boolean enabled) {
        boolean done = historyService.setEnabled(enabled);
        if (enabled && done) {
            // Stored identifiers must not be used again.
            ids.continueAfter(historyService.highestRequirementNumber());
        }
        return done;
    }

    /** Saves the settings, finishes pending work and closes the history. */
    public void shutdown() {
        runner.shutdown(historyService::close);
        logging.stop();
    }

    /** Returns the generation service. */
    public GenerationService generationService() {
        return generationService;
    }

    /** Returns the history service. */
    public HistoryService historyService() {
        return historyService;
    }

    /** Returns the options service. */
    public OptionsService optionsService() {
        return optionsService;
    }

    /** Returns the background thread. */
    public BackgroundRunner backgroundRunner() {
        return runner;
    }

    /** Returns a message about a problem during start-up, or "". */
    public String startupNotice() {
        return startupNotice;
    }
}
