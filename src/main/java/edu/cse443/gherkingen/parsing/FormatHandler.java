package edu.cse443.gherkingen.parsing;

import edu.cse443.gherkingen.domain.InputError;
import edu.cse443.gherkingen.domain.Requirement;
import edu.cse443.gherkingen.domain.RequirementFormat;
import java.util.List;

/** Bundles the detection, syntax check, parser and adapter of one requirement format. */
public interface FormatHandler {

    /** Returns the format. */
    RequirementFormat format();

    /** Returns whether the keywords of {@code text} indicate this format (FR-6). */
    boolean matches(String text);

    /** Returns the syntax errors of {@code text}; empty if the syntax is valid (FR-19). */
    List<InputError> checkSyntax(String text);

    /** Returns the format-specific requirement with its parts (FR-10, FR-11, FR-12). */
    Requirement parse(Requirement requirement, List<Token> tokens);

    /** Returns the adapter that belongs to this format. */
    FormatAdapter adapter();
}
