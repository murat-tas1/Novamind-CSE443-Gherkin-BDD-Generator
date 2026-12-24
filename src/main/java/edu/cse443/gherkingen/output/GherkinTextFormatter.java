package edu.cse443.gherkingen.output;

import edu.cse443.gherkingen.domain.GherkinFeature;
import edu.cse443.gherkingen.domain.GherkinScenario;
import edu.cse443.gherkingen.domain.GherkinStep;

/** Renders features as Gherkin with two spaces per nesting level (FR-36, NFR-24, NFR-26). */
public final class GherkinTextFormatter implements ScenarioFormatter {

    private final String indent = "  ";

    @Override
    public String format(GherkinFeature feature) {
        StringBuilder sb = new StringBuilder("Feature: ").append(feature.name()).append('\n');
        if (!feature.description().isBlank()) {
            for (String line : feature.description().split("\\R")) {
                sb.append(indent).append(line.trim()).append('\n');
            }
        }
        for (GherkinScenario scenario : feature.scenarios()) {
            sb.append('\n');
            formatScenario(scenario, sb);
        }
        return sb.toString();
    }

    private void formatScenario(GherkinScenario scenario, StringBuilder sb) {
        sb.append(indent).append("Scenario: ").append(scenario.title()).append('\n');
        for (GherkinStep step : scenario.steps()) {
            sb.append(indent).append(indent).append(step.keyword().text()).append(' ').append(step.text()).append('\n');
        }
    }

    @Override
    public String fileExtension() {
        return ".feature";
    }
}
