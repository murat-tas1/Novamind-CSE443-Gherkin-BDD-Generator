package edu.cse443.gherkingen.parsing;

import edu.cse443.gherkingen.domain.Requirement;
import edu.cse443.gherkingen.domain.RequirementModel;

/** Adapter: converts a format-specific requirement into the common model (FR-13). */
public interface FormatAdapter {

    /** Returns the format-independent model of {@code requirement}. */
    RequirementModel adapt(Requirement requirement);
}
