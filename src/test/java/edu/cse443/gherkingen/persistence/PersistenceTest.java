package edu.cse443.gherkingen.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTimeout;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.cse443.gherkingen.TestSupport;
import edu.cse443.gherkingen.domain.AppSettings;
import edu.cse443.gherkingen.domain.EarsRequirement;
import edu.cse443.gherkingen.domain.GenerationOptions;
import edu.cse443.gherkingen.domain.GenerationRecord;
import edu.cse443.gherkingen.domain.RecordSummary;
import edu.cse443.gherkingen.domain.Requirement;
import edu.cse443.gherkingen.domain.RequirementFormat;
import edu.cse443.gherkingen.output.GherkinTextFormatter;
import edu.cse443.gherkingen.pipeline.ProcessingContext;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.stream.Collectors;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class PersistenceTest {

    @TempDir
    Path folder;

    private DatabaseManager db;
    private SqliteHistoryRepository repository;

    @BeforeEach
    void open() {
        db = new DatabaseManager(folder.resolve("data/history.db"));
        db.open();
        repository = new SqliteHistoryRepository(db, new RecordMapper());
    }

    @AfterEach
    void close() {
        repository.close();
    }

    private GenerationRecord record(int number, String text, String collection) {
        ProcessingContext ctx = TestSupport.generate(text, GenerationOptions.all());
        Requirement r = ctx.getRequirement();
        return new GenerationRecord("rec-" + number, Instant.ofEpochSecond(1_700_000_000L + number),
                String.format("REQ-%04d", number), text, r.getFormat(),
                r instanceof EarsRequirement ? ((EarsRequirement) r).getPattern() : null, Instant.EPOCH,
                ctx.getOptions(), ctx.getModel().root(), List.of(ctx.getFeature()),
                new GherkinTextFormatter().format(ctx.getFeature()), ctx.getErrors(), collection, collection);
    }

    @Test
    void a_record_is_restored_completely() {
        GenerationRecord saved = record(7, "While the door is open and the door is closed, the lift shall not move.",
                "lift.txt");
        repository.save(saved);
        GenerationRecord loaded = repository.findById("rec-7").orElseThrow();
        assertEquals(saved.requirementText(), loaded.requirementText());
        assertEquals(saved.format(), loaded.format());
        assertEquals(saved.earsPattern(), loaded.earsPattern());
        assertEquals(saved.options(), loaded.options());
        assertEquals(saved.generatedAt(), loaded.generatedAt());
        assertEquals("lift.txt", loaded.collectionName());
        assertEquals(1, loaded.warnings().size());
        RecordMapper mapper = new RecordMapper();
        assertEquals(mapper.treeToJson(saved.syntaxTree()), mapper.treeToJson(loaded.syntaxTree()));
        // The restored objects, not only the stored text, give the same Gherkin and trace links.
        assertEquals(saved.gherkinText(), new GherkinTextFormatter().format(loaded.features().get(0)));
        assertEquals(saved.features().get(0).scenarios().get(0).steps().get(0).traceLinks(),
                loaded.features().get(0).scenarios().get(0).steps().get(0).traceLinks());
        assertEquals(7, repository.highestRequirementNumber());
    }

    @Test
    void searches_newest_first_and_treats_input_as_text() {
        repository.save(record(1, TestSupport.LOGIN_STORY, null));
        repository.save(record(2, TestSupport.LOCKOUT, null));
        assertEquals(List.of("rec-2", "rec-1"), ids("", null));
        assertEquals(List.of("rec-2"), ids("LOCK the user", null));
        assertEquals(List.of("rec-1"), ids("", RequirementFormat.USER_STORY));
        assertEquals(List.of("rec-2"), ids("REQ-0002", null));
        assertEquals(List.of(), ids("%", null));
        assertEquals(List.of(), ids("'; DROP TABLE requirement; --", null));
        assertEquals(2, ids("", null).size());
    }

    private List<String> ids(String query, RequirementFormat format) {
        return repository.search(query, format).stream().map(RecordSummary::recordId).collect(Collectors.toList());
    }

    @Test
    void deleting_removes_all_related_rows() throws SQLException {
        repository.save(record(1, TestSupport.LOCKOUT, "a.txt"));
        repository.save(record(2, TestSupport.LOGIN_STORY, null));
        repository.delete("rec-1");
        repository.delete("rec-2");
        for (String table : List.of("requirement", "requirement_set", "generation_record", "gherkin_feature",
                "gherkin_scenario", "gherkin_step", "trace_link", "processing_error")) {
            db.read(c -> {
                try (Statement st = c.createStatement(); ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM " + table)) {
                    assertEquals(0, rs.getInt(1), table);
                }
            });
        }
        assertTrue(repository.findById("rec-1").isEmpty());
    }

    @Test
    void a_failed_save_leaves_nothing_behind() {
        repository.save(record(1, TestSupport.LOCKOUT, null));
        assertThrows(PersistenceException.class, () -> repository.save(record(1, TestSupport.LOGIN_STORY, null)));
        assertEquals(1, repository.search("", null).size());
    }

    @Test
    void data_survives_reopening_and_schema_is_versioned() {
        repository.save(record(1, TestSupport.LOCKOUT, null));
        repository.close();
        assertThrows(PersistenceException.class, () -> repository.search("", null));
        open();
        assertEquals(1, db.getSchemaVersion());
        assertEquals(1, repository.search("", null).size());
        assertFalse(db.wasRecovered());
    }

    @Test
    void a_damaged_database_is_kept_and_replaced() throws IOException {
        repository.close();
        Path file = folder.resolve("data/history.db");
        Files.writeString(file, "this is not a database".repeat(100));
        open();
        assertTrue(db.wasRecovered());
        assertTrue(Files.exists(folder.resolve("data/history.db.bak")));
        repository.save(record(1, TestSupport.LOCKOUT, null));
        assertEquals(1, repository.search("", null).size());
    }

    @Test
    void lists_one_thousand_records_within_a_second() throws SQLException {
        GenerationRecord template = record(1, TestSupport.LOCKOUT, null);
        for (int i = 1; i <= 1000; i++) {
            repository.save(new GenerationRecord("rec-" + i, template.generatedAt().plusSeconds(i),
                    String.format("REQ-%04d", i), template.requirementText(), template.format(), template.earsPattern(),
                    template.submittedAt(), template.options(), template.syntaxTree(), template.features(),
                    template.gherkinText(), List.of(), null, null));
        }
        List<RecordSummary> all = assertTimeout(Duration.ofSeconds(1), () -> repository.search("", null));
        assertEquals(1000, all.size());
        assertEquals(2, all.get(0).scenarioCount());
    }

    @Test
    void null_repository_accepts_everything_and_stores_nothing() {
        try (HistoryRepository none = new NullHistoryRepository()) {
            none.save(record(1, TestSupport.LOCKOUT, null));
            none.delete("rec-1");
            assertTrue(none.findById("rec-1").isEmpty());
            assertEquals(List.of(), none.search("", null));
            assertEquals(0, none.highestRequirementNumber());
        }
    }

    @Test
    void settings_are_restored_and_invalid_entries_ignored() throws IOException {
        Path file = folder.resolve("settings.properties");
        SettingsStore store = new SettingsStore(file);
        assertEquals(AppSettings.defaults(), store.load());
        AppSettings changed = AppSettings.defaults().withOptions(GenerationOptions.normalOnly()).withHistoryEnabled(false)
                .withLastExportFolder("C:\\Çalışma\\out").withLastImportFolder("/tmp").withWindowSize(900, 700);
        store.save(changed);
        assertEquals(changed, store.load());
        Files.writeString(file, "window.width=abc\nhistory.enabled=maybe\nflow.BOUNDARY=false\nbad=\\u12");
        AppSettings broken = store.load();
        assertEquals(AppSettings.defaults(), broken, "an unreadable file gives the defaults");
        Files.writeString(file, "window.width=abc\nhistory.enabled=maybe\nflow.BOUNDARY=false\n");
        assertEquals(1180, store.load().windowWidth());
        assertTrue(store.load().historyEnabled());
        assertFalse(store.load().options().isEnabled(edu.cse443.gherkingen.domain.ScenarioType.BOUNDARY));
    }
}
