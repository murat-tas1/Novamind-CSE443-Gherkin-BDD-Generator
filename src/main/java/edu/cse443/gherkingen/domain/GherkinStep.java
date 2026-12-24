package edu.cse443.gherkingen.domain;

import java.util.List;
import java.util.Objects;

/** One step of a scenario. Immutable. */
public final class GherkinStep {

    private final StepKeyword keyword;
    private final String text;
    private final int position;
    private final List<TraceLink> traceLinks;

    /** Creates a step; at least one trace link is required (DG-12). */
    public GherkinStep(StepKeyword keyword, String text, int position, List<TraceLink> traceLinks) {
        this.keyword = Objects.requireNonNull(keyword);
        this.text = Objects.requireNonNull(text);
        this.position = position;
        this.traceLinks = List.copyOf(traceLinks);
        if (this.traceLinks.isEmpty()) {
            throw new IllegalArgumentException("A step needs at least one trace link");
        }
    }

    /** Returns the keyword. */
    public StepKeyword keyword() {
        return keyword;
    }

    /** Returns the text after the keyword. */
    public String text() {
        return text;
    }

    /** Returns the position in the scenario, starting at 1. */
    public int position() {
        return position;
    }

    /** Returns the links to the syntax nodes. */
    public List<TraceLink> traceLinks() {
        return traceLinks;
    }
}
