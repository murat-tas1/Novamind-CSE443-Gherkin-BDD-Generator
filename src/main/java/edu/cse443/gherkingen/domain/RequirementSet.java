package edu.cse443.gherkingen.domain;

import java.util.List;
import java.util.Objects;

/** A collection of requirements imported from one file. */
public final class RequirementSet {

    private final String setId;
    private final String sourceFile;
    private final List<Requirement> requirements;

    /** Creates a collection. */
    public RequirementSet(String setId, String sourceFile, List<Requirement> requirements) {
        this.setId = Objects.requireNonNull(setId);
        this.sourceFile = Objects.requireNonNull(sourceFile);
        this.requirements = List.copyOf(requirements);
    }

    /** Returns the unique identifier of the collection. */
    public String getSetId() {
        return setId;
    }

    /** Returns the name of the imported file. */
    public String getSourceFile() {
        return sourceFile;
    }

    /** Returns the requirements in file order. */
    public List<Requirement> requirements() {
        return requirements;
    }
}
