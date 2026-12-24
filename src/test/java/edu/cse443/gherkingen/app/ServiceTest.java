package edu.cse443.gherkingen.app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.cse443.gherkingen.TestSupport;
import edu.cse443.gherkingen.domain.ErrorCode;
import edu.cse443.gherkingen.domain.FormatChoice;
import edu.cse443.gherkingen.domain.GenerationOptions;
import edu.cse443.gherkingen.domain.GenerationRecord;
import edu.cse443.gherkingen.domain.InputError;
import edu.cse443.gherkingen.domain.RecordSummary;
import edu.cse443.gherkingen.domain.RequirementFormat;
import edu.cse443.gherkingen.domain.RequirementStatus;
import edu.cse443.gherkingen.persistence.HistoryRepository;
import edu.cse443.gherkingen.persistence.PersistenceException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Tests the use cases through the services, with a real database in a temporary folder. */
class ServiceTest {

    @TempDir
    Path home;

    private ApplicationContext context;
    private DefaultGenerationService service;

    @BeforeEach
    void start() {
        context = new ApplicationContext(home.resolve("app"));
        context.start();
        service = (DefaultGenerationService) context.generationService();
    }

    @AfterEach
    void stop() {
        context.shutdown();
    }

    @Test
    void generates_exports_and_records() throws IOException {
        GenerationResult result = service.generate(TestSupport.LOCKOUT, FormatChoice.AUTO_DETECT,
                GenerationOptions.defaults());
        assertTrue(result.isSuccess());
        assertEquals("REQ-0001", result.requirement().getId());
        assertEquals("Scenario Construction", result.stageReached());
        Path file = service.export(result.feature(), home.resolve(service.proposedFileName(result.feature())));
        assertEquals(result.gherkinText(), Files.readString(file));
        assertEquals(RequirementStatus.EXPORTED, result.requirement().getStatus());
        assertTrue(Files.size(service.exportTrace(result.feature(), home.resolve("trace.csv"))) > 0);

        RecordSummary summary = context.historyService().search("lock", RequirementFormat.EARS).get(0);
        assertEquals(result.gherkinText(), context.historyService().load(summary.recordId()).gherkinText());
        context.historyService().delete(summary.recordId());
        assertThrows(IllegalStateException.class, () -> context.historyService().load(summary.recordId()));
    }

    @Test
    void identifiers_continue_after_a_restart() {
        service.generate(TestSupport.LOCKOUT, FormatChoice.AUTO_DETECT, GenerationOptions.defaults());
        stop();
        start();
        assertEquals("REQ-0002", service.generate(TestSupport.LOCKOUT, FormatChoice.EARS,
                GenerationOptions.defaults()).requirement().getId());
        assertEquals(2, context.historyService().search("", null).size());
    }

    @Test
    void validates_without_generating() {
        assertTrue(service.validate(TestSupport.LOCKOUT, FormatChoice.AUTO_DETECT).isValid());
        assertFalse(service.validate("", FormatChoice.AUTO_DETECT).isValid());
        ValidationResult wrongFormat = service.validate(TestSupport.LOCKOUT, FormatChoice.USER_STORY);
        assertEquals(ErrorCode.SYNTAX_ERROR, wrongFormat.errors().get(0).code());
        assertEquals(0, context.historyService().search("", null).size());
        assertEquals(3, service.formatChoices().size());
        assertEquals(5, service.stageNames().size());
    }

    @Test
    void empty_text_is_reported() {
        GenerationResult result = service.generate(" ", FormatChoice.AUTO_DETECT, GenerationOptions.defaults());
        assertFalse(result.isSuccess());
        assertNull(result.requirement());
        assertEquals(ErrorCode.EMPTY_REQUIREMENT, result.errors().get(0).code());
    }

    @Test
    void a_failing_requirement_does_not_stop_the_collection() throws IOException {
        List<Integer> progress = new ArrayList<>();
        CollectionResult result = service.process(Path.of("samples/login-requirements.txt"),
                GenerationOptions.defaults(), (done, total) -> progress.add(done), () -> false);
        assertEquals(12, result.results().size());
        assertEquals(10, result.succeeded());
        assertEquals(2, result.failed());
        assertEquals(ErrorCode.UNSUPPORTED_FORMAT, result.results().get(3).errors().get(0).code());
        assertEquals(ErrorCode.INCOMPLETE_EXPECTED_BEHAVIOR, result.results().get(5).errors().get(0).code());
        assertEquals(12, progress.get(progress.size() - 1));
        assertEquals(10, context.historyService().search("login-requirements", null).size());
        List<edu.cse443.gherkingen.domain.GherkinFeature> features = new ArrayList<>();
        result.results().stream().filter(GenerationResult::isSuccess).forEach(r -> features.add(r.feature()));
        assertEquals(10, service.exportAll(features, home).size());
    }

    @Test
    void a_stopped_import_keeps_its_results() {
        int[] calls = new int[1];
        CollectionResult result = service.process(Path.of("samples/login-requirements.txt"),
                GenerationOptions.normalOnly(), (done, total) -> { }, () -> calls[0]++ == 3);
        assertEquals(3, result.results().size());
        assertTrue(result.isPartial());
        assertThrows(InputError.class, () -> service.process(home.resolve("missing.txt"),
                GenerationOptions.defaults(), (done, total) -> { }, () -> false));
    }

    @Test
    void history_can_be_switched_off_and_on() {
        OptionsService options = context.optionsService();
        assertEquals("", options.saveSettings(options.getSettings().withHistoryEnabled(false)));
        assertFalse(context.historyService().isEnabled());
        assertTrue(service.generate(TestSupport.LOCKOUT, FormatChoice.EARS, GenerationOptions.defaults()).isSuccess());
        assertEquals("", options.saveSettings(options.getSettings().withHistoryEnabled(true)));
        assertEquals(0, context.historyService().search("", null).size());
        options.save(GenerationOptions.normalOnly());
        assertEquals(GenerationOptions.normalOnly(), options.getOptions());
    }

    @Test
    void an_unavailable_history_does_not_prevent_generation() throws IOException {
        Path blocked = Files.writeString(home.resolve("file"), "x");
        ApplicationContext other = new ApplicationContext(blocked.resolve("app"));
        other.start();
        assertFalse(other.startupNotice().isEmpty());
        assertFalse(other.historyService().isEnabled());
        assertTrue(other.generationService().generate(TestSupport.LOCKOUT, FormatChoice.EARS,
                GenerationOptions.defaults()).isSuccess());
        other.shutdown();
    }

    @Test
    void a_damaged_history_is_reported_at_start() throws IOException {
        stop();
        for (String suffix : List.of("-wal", "-shm")) {
            Files.deleteIfExists(home.resolve("app/history.db" + suffix));
        }
        Files.writeString(home.resolve("app/history.db"), "damaged".repeat(500));
        start();
        assertTrue(context.startupNotice().contains("history.db.bak"));
        assertTrue(context.historyService().isEnabled());
    }

    @Test
    void repeated_storage_failures_switch_the_history_off() {
        DefaultHistoryService history = new DefaultHistoryService(FailingRepository::new);
        assertTrue(history.setEnabled(true));
        GenerationRecord record = null;
        assertTrue(history.record(record).contains("could not be saved"));
        assertThrows(IllegalStateException.class, () -> history.search("", null));
        history.record(record);
        assertTrue(history.record(record).contains("switched off"));
        assertFalse(history.isEnabled());
        assertEquals("", history.record(record));
    }

    @Test
    void every_example_works() {
        assertEquals(7, ExampleCatalog.examples().size());
        for (ExampleCatalog.Example example : ExampleCatalog.examples()) {
            assertNotNull(service.generate(example.text(), FormatChoice.AUTO_DETECT, GenerationOptions.all()).feature(),
                    example.name());
        }
    }

    private static final class FailingRepository implements HistoryRepository {
        private static PersistenceException failure() {
            return new PersistenceException("disk full", null);
        }

        @Override
        public void save(GenerationRecord record) {
            throw failure();
        }

        @Override
        public Optional<GenerationRecord> findById(String recordId) {
            throw failure();
        }

        @Override
        public List<RecordSummary> search(String query, RequirementFormat format) {
            throw failure();
        }

        @Override
        public void delete(String recordId) {
            throw failure();
        }

        @Override
        public int highestRequirementNumber() {
            return 0;
        }

        @Override
        public void close() {
            // Nothing to close.
        }
    }
}
