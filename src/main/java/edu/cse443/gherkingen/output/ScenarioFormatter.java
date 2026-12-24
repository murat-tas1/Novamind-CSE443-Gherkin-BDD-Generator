package edu.cse443.gherkingen.output;

import edu.cse443.gherkingen.domain.GherkinFeature;

/** Strategy that renders a feature in one output format (NFR-15). */
public interface ScenarioFormatter {

    /** Returns the feature as text. */
    String format(GherkinFeature feature);

    /** Returns the file extension with its dot, for example {@code .feature}. */
    String fileExtension();
}
