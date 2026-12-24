package edu.cse443.gherkingen.input;

import edu.cse443.gherkingen.domain.FormatChoice;
import edu.cse443.gherkingen.domain.Requirement;
import edu.cse443.gherkingen.domain.RequirementSet;
import java.nio.file.Path;

/** Creates requirements from text or files. */
public interface RequirementSource {

    /**
     * Creates a requirement with a new identifier (FR-1, FR-7).
     *
     * @throws edu.cse443.gherkingen.domain.InputError if the text is empty or too long (FR-8)
     */
    Requirement create(String text, FormatChoice format);

    /**
     * Reads a UTF-8 file and creates one requirement per paragraph (FR-2).
     *
     * @throws edu.cse443.gherkingen.domain.InputError if the file is missing, too large, not UTF-8 or empty
     */
    RequirementSet readCollection(Path file);
}
