package edu.cse443.gherkingen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/** Checks the layer rules of the SDD in the source code (DG-2, DG-11). */
class ArchitectureTest {

    private static final Path SOURCES = Path.of("src/main/java/edu/cse443/gherkingen");
    private static final Map<String, Set<String>> ALLOWED = Map.of(
            "domain", Set.of(),
            "input", Set.of("domain"),
            "parsing", Set.of("domain"),
            "generation", Set.of("domain"),
            "pipeline", Set.of("domain", "parsing", "generation"),
            "output", Set.of("domain"),
            "persistence", Set.of("domain"),
            "app", Set.of("domain", "input", "parsing", "generation", "pipeline", "output", "persistence"),
            "ui", Set.of("domain", "app"));

    private static List<Path> sources() throws IOException {
        try (Stream<Path> files = Files.walk(SOURCES)) {
            return files.filter(f -> f.toString().endsWith(".java")).sorted().collect(Collectors.toList());
        }
    }

    @Test
    void packages_use_only_lower_layers() throws IOException {
        Pattern use = Pattern.compile("edu\\.cse443\\.gherkingen\\.(\\w+)\\.");
        List<String> violations = new ArrayList<>();
        for (Path file : sources()) {
            String own = file.getParent().getFileName().toString();
            Matcher m = use.matcher(Files.readString(file));
            while (m.find()) {
                if (!m.group(1).equals(own) && !ALLOWED.get(own).contains(m.group(1))) {
                    violations.add(file.getFileName() + " uses " + m.group(1));
                }
            }
        }
        assertEquals(List.of(), violations);
    }

    @Test
    void only_persistence_knows_sql_and_nothing_uses_the_network() throws IOException {
        for (Path file : sources()) {
            String code = Files.readString(file);
            if (!file.getParent().endsWith("persistence")) {
                assertTrue(!code.contains("java.sql") && !code.contains("com.google.gson"), file.toString());
            }
            assertTrue(!Pattern.compile("java\\.net\\.|javax\\.net|java\\.rmi|WebView").matcher(code).find(),
                    file.toString());
        }
    }

    @Test
    void all_public_types_are_documented() throws IOException {
        for (Path file : sources()) {
            String code = Files.readString(file);
            Matcher m = Pattern.compile("(?m)^public ").matcher(code);
            if (m.find()) {
                String before = code.substring(0, m.start()).trim();
                assertTrue(before.endsWith("*/") || before.endsWith("@FunctionalInterface"), file.toString());
            }
        }
    }
}
