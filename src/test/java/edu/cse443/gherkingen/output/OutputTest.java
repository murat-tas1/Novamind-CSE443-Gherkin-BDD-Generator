package edu.cse443.gherkingen.output;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.cse443.gherkingen.TestSupport;
import edu.cse443.gherkingen.domain.ErrorCode;
import edu.cse443.gherkingen.domain.GenerationError;
import edu.cse443.gherkingen.domain.GherkinFeature;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class OutputTest {

    @TempDir
    Path folder;

    private final GherkinFeature feature = TestSupport.generate(TestSupport.LOCKOUT).getFeature();
    private final FeatureExporter exporter =
            new FeatureExporter(new GherkinTextFormatter(), new GherkinOutputVerifier(), new FileNameSanitizer());

    @Test
    void verifier_uses_the_cucumber_grammar() {
        GherkinOutputVerifier verifier = new GherkinOutputVerifier();
        assertEquals(List.of(), verifier.verify("Feature: x\n  Scenario: y\n    When a\n    Then b\n"));
        assertFalse(verifier.verify("Feature: x\n  Scenario: y\n    When a\n    Whenever b\n").isEmpty());
        assertFalse(verifier.verify("").isEmpty());
    }

    @Test
    void file_names_are_safe() {
        FileNameSanitizer s = new FileNameSanitizer();
        assertEquals("lock_the_user_account", s.toFileName("Lock the user account"));
        assertEquals("etcpasswd", s.toFileName("../../etc/passwd"));
        assertEquals("feature", s.toFileName("???"));
        assertEquals("con_feature", s.toFileName("CON"));
        assertTrue(s.toFileName("word ".repeat(50)).length() <= 60);
    }

    @Test
    void exports_one_feature_and_replaces_the_file() throws IOException {
        Path file = exporter.export(feature, folder.resolve("lockout"));
        assertEquals("lockout.feature", file.getFileName().toString());
        assertEquals(TestSupport.resource("golden/lockout.feature"), Files.readString(exporter.export(feature, file)));
        try (Stream<Path> files = Files.list(folder)) {
            assertEquals(1, files.count(), "no temporary file remains");
        }
    }

    @Test
    void exports_all_features_without_overwriting() throws IOException {
        List<Path> files = exporter.exportAll(List.of(feature, feature), folder);
        files = Stream.concat(files.stream(), exporter.exportAll(List.of(feature), folder).stream())
                .collect(Collectors.toList());
        assertEquals(List.of("lock_the_user_account.feature", "lock_the_user_account_2.feature",
                "lock_the_user_account_3.feature"),
                files.stream().map(f -> f.getFileName().toString()).collect(Collectors.toList()));
    }

    @Test
    void refuses_invalid_gherkin_and_unwritable_targets() {
        ScenarioFormatter broken = new ScenarioFormatter() {
            @Override
            public String format(GherkinFeature f) {
                return "nonsense";
            }

            @Override
            public String fileExtension() {
                return ".feature";
            }
        };
        FeatureExporter bad = new FeatureExporter(broken, new GherkinOutputVerifier(), new FileNameSanitizer());
        assertEquals(ErrorCode.INVALID_OUTPUT, assertThrows(GenerationError.class,
                () -> bad.export(feature, folder.resolve("x.feature"))).code());
        assertFalse(Files.exists(folder.resolve("x.feature")));
        assertThrows(IOException.class, () -> exporter.export(feature, folder.resolve("no/such/folder.feature")));
    }

    @Test
    void trace_report_lists_every_link() throws IOException {
        Path csv = new TraceReportExporter().exportCsv(feature, folder.resolve("trace.csv"));
        List<String> lines = Files.readAllLines(csv);
        long links = feature.scenarios().stream().flatMap(s -> s.steps().stream())
                .mapToLong(s -> s.traceLinks().size()).sum();
        assertEquals(links + 1, lines.size());
        assertTrue(lines.get(1).startsWith("REQ-0001,User account is locked"));
    }

    @Test
    void csv_quotes_special_characters() throws IOException {
        GherkinFeature quoted = TestSupport.generate("When the user presses the \"Stop, now\" button, the machine "
                + "shall stop.").getFeature();
        String csv = Files.readString(new TraceReportExporter().exportCsv(quoted, folder.resolve("q.csv")));
        assertTrue(csv.contains("\"the user presses the \"\"Stop, now\"\" button\""));
    }
}
