package edu.cse443.gherkingen.domain;

import java.util.List;
import java.util.Objects;

/** A titled, ordered list of steps. Immutable; created by the ScenarioBuilder. */
public final class GherkinScenario {

    private final String title;
    private final ScenarioType type;
    private final List<GherkinStep> steps;

    /** Creates a scenario. */
    public GherkinScenario(String title, ScenarioType type, List<GherkinStep> steps) {
        this.title = Objects.requireNonNull(title);
        this.type = Objects.requireNonNull(type);
        this.steps = List.copyOf(steps);
    }

    /** Returns the title. */
    public String title() {
        return title;
    }

    /** Returns the flow type. */
    public ScenarioType type() {
        return type;
    }

    /** Returns the ordered steps. */
    public List<GherkinStep> steps() {
        return steps;
    }

    @Override
    public String toString() {
        return title;
    }
}
