package edu.cse443.gherkingen.input;

import edu.cse443.gherkingen.domain.ErrorCode;
import edu.cse443.gherkingen.domain.FormatChoice;
import edu.cse443.gherkingen.domain.InputError;
import edu.cse443.gherkingen.domain.Requirement;
import edu.cse443.gherkingen.domain.RequirementSet;
import edu.cse443.gherkingen.domain.SubmittedRequirement;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Reads requirements from the editor or from UTF-8 text files. */
public final class TextRequirementSource implements RequirementSource {

    /** Longest accepted requirement in characters. */
    public static final int MAX_REQUIREMENT_LENGTH = 10_000;

    private static final long DEFAULT_MAX_FILE_BYTES = 5L * 1024 * 1024;
    private static final String STAGE = "Requirement Input";

    private final RequirementSplitter splitter;
    private final IdGenerator ids;
    private final long maxFileBytes;

    /** Creates a source with the default file limit of 5 MB. */
    public TextRequirementSource(RequirementSplitter splitter, IdGenerator ids) {
        this(splitter, ids, DEFAULT_MAX_FILE_BYTES);
    }

    TextRequirementSource(RequirementSplitter splitter, IdGenerator ids, long maxFileBytes) {
        this.splitter = splitter;
        this.ids = ids;
        this.maxFileBytes = maxFileBytes;
    }

    @Override
    public Requirement create(String text, FormatChoice format) {
        if (text == null || text.isBlank()) {
            throw new InputError(ErrorCode.EMPTY_REQUIREMENT, STAGE, "(no text)",
                    "The requirement is empty.",
                    "Enter requirement text, for example \"When the user clicks Save, the system shall store "
                            + "the document.\"");
        }
        if (text.length() > MAX_REQUIREMENT_LENGTH) {
            throw new InputError(ErrorCode.REQUIREMENT_TOO_LONG, STAGE, text.substring(0, 60) + "…",
                    "The requirement has " + text.length() + " characters; at most " + MAX_REQUIREMENT_LENGTH
                            + " are allowed.",
                    "Enter one requirement at a time, or import several requirements from a text file.");
        }
        return new SubmittedRequirement(ids.nextRequirementId(), text, format, Instant.now());
    }

    @Override
    public RequirementSet readCollection(Path file) {
        String name = String.valueOf(file.getFileName());
        List<String> paragraphs = splitter.split(decodeUtf8(file));
        if (paragraphs.isEmpty()) {
            throw fileError(name, "The file contains no requirements.",
                    "Write one requirement per paragraph and separate the paragraphs with a blank line.");
        }
        List<Requirement> requirements = new ArrayList<>();
        for (String paragraph : paragraphs) {
            // Length is checked by the pipeline, so one oversized paragraph does not stop the collection.
            requirements.add(new SubmittedRequirement(ids.nextRequirementId(), paragraph,
                    FormatChoice.AUTO_DETECT, Instant.now()));
        }
        return new RequirementSet(UUID.randomUUID().toString(), name, requirements);
    }

    private String decodeUtf8(Path file) {
        String name = String.valueOf(file.getFileName());
        try {
            if (!Files.isRegularFile(file)) {
                throw fileError(name, "The file does not exist.", "Choose an existing text file.");
            }
            if (Files.size(file) > maxFileBytes) {
                throw fileError(name, "The file is larger than " + maxFileBytes / (1024 * 1024) + " MB.",
                        "Split the requirements into several smaller files.");
            }
            String text = StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(Files.readAllBytes(file))).toString();
            return text.startsWith("\uFEFF") ? text.substring(1) : text;
        } catch (CharacterCodingException e) {
            throw fileError(name, "The file is not valid UTF-8 text.",
                    "Save the file with the encoding UTF-8 and import it again.");
        } catch (IOException e) {
            throw fileError(name, "The file could not be read.",
                    "Check that the file is not locked and that you are allowed to read it.");
        }
    }

    private InputError fileError(String name, String reason, String action) {
        return new InputError(ErrorCode.UNREADABLE_FILE, STAGE, name, reason, action);
    }
}
