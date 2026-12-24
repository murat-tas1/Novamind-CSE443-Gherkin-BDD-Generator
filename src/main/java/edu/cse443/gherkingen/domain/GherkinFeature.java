package edu.cse443.gherkingen.domain;

import java.util.List;
import java.util.Objects;

/** All scenarios generated from one requirement. Immutable. */
public final class GherkinFeature {

    private final String name;
    private final String description;
    private final String sourceRequirementId;
    private final List<GherkinScenario> scenarios;

    /** Creates a feature with at least one scenario. */
    public GherkinFeature(String name, String description, String sourceRequirementId,
            List<GherkinScenario> scenarios) {
        this.name = Objects.requireNonNull(name);
        this.description = Objects.requireNonNull(description);
        this.sourceRequirementId = Objects.requireNonNull(sourceRequirementId);
        this.scenarios = List.copyOf(scenarios);
        if (this.scenarios.isEmpty()) {
            throw new IllegalArgumentException("A feature needs at least one scenario");
        }
    }

    /** Returns the name. */
    public String name() {
        return name;
    }

    /** Returns the free text below the name; may have several lines or be empty. */
    public String description() {
        return description;
    }

    /** Returns the identifier of the requirement. */
    public String sourceRequirementId() {
        return sourceRequirementId;
    }

    /** Returns the ordered scenarios. */
    public List<GherkinScenario> scenarios() {
        return scenarios;
    }
}
