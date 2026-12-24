package edu.cse443.gherkingen.input;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.cse443.gherkingen.domain.ErrorCode;
import edu.cse443.gherkingen.domain.FormatChoice;
import edu.cse443.gherkingen.domain.InputError;
import edu.cse443.gherkingen.domain.RequirementSet;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class InputTest {

    @TempDir
    Path folder;

    private final TextRequirementSource source =
            new TextRequirementSource(new RequirementSplitter(), new IdGenerator(), 100);

    @Test
    void identifiers_are_unique_and_continue_after_stored_ones() {
        IdGenerator ids = new IdGenerator();
        assertEquals("REQ-0001", ids.nextRequirementId());
        ids.continueAfter(41);
        assertEquals("REQ-0042", ids.nextRequirementId());
        ids.continueAfter(3);
        assertEquals("REQ-0043", ids.nextRequirementId());
    }

    @Test
    void splits_at_blank_lines_and_skips_comments() {
        assertEquals(List.of("first line second line", "third"),
                new RequirementSplitter().split("# comment\r\nfirst line\r\n second line\r\n \t\r\n\r\nthird\r\n"));
    }

    @Test
    void refuses_empty_and_oversized_text() {
        assertEquals(ErrorCode.EMPTY_REQUIREMENT,
                assertThrows(InputError.class, () -> source.create("  \n", FormatChoice.AUTO_DETECT)).code());
        assertEquals(ErrorCode.REQUIREMENT_TOO_LONG,
                assertThrows(InputError.class, () -> source.create("x".repeat(10_001), FormatChoice.EARS)).code());
    }

    @Test
    void reads_utf8_with_and_without_byte_order_mark() throws IOException {
        Path file = Files.writeString(folder.resolve("a.txt"), "\uFEFFÖğrenci bir.\n\nİki.");
        RequirementSet set = source.readCollection(file);
        assertEquals("a.txt", set.getSourceFile());
        assertEquals("Öğrenci bir.", set.requirements().get(0).getRawText());
        assertEquals("REQ-0002", set.requirements().get(1).getId());
    }

    @Test
    void refuses_unusable_files() throws IOException {
        Path latin = Files.write(folder.resolve("latin.txt"), new byte[] {(byte) 0xFC, 'x'});
        assertTrue(error(latin).reason().contains("UTF-8"));
        assertTrue(error(Files.writeString(folder.resolve("big.txt"), "x".repeat(101))).reason().contains("larger"));
        assertTrue(error(folder.resolve("missing.txt")).reason().contains("does not exist"));
        assertTrue(error(Files.writeString(folder.resolve("empty.txt"), "\n\n")).reason().contains("no requirements"));
    }

    private InputError error(Path file) {
        InputError e = assertThrows(InputError.class, () -> source.readCollection(file));
        assertEquals(ErrorCode.UNREADABLE_FILE, e.code());
        return e;
    }
}
