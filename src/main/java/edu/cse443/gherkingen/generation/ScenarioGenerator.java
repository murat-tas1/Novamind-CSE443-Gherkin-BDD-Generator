package edu.cse443.gherkingen.generation;

import edu.cse443.gherkingen.domain.ErrorCode;
import edu.cse443.gherkingen.domain.GenerationError;
import edu.cse443.gherkingen.domain.GenerationOptions;
import edu.cse443.gherkingen.domain.GherkinFeature;
import edu.cse443.gherkingen.domain.GherkinScenario;
import edu.cse443.gherkingen.domain.GherkinStep;
import edu.cse443.gherkingen.domain.RequirementModel;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/** Applies the flow strategies in a fixed order and groups the scenarios into one feature (FR-35). */
public final class ScenarioGenerator {

    private final List<FlowStrategy> strategies;
    private final StepPhraser phraser;

    /** Creates a generator; the order of the strategies is the order of the scenarios. */
    public ScenarioGenerator(List<FlowStrategy> strategies, StepPhraser phraser) {
        this.strategies = List.copyOf(strategies);
        this.phraser = phraser;
    }

    /** Creates the generator with the seven standard strategies. */
    public static ScenarioGenerator standard() {
        return new ScenarioGenerator(List.of(new NormalFlowStrategy(), new UnwantedBehaviorFlowStrategy(),
                new BoundaryFlowStrategy(), new InvalidInputFlowStrategy(), new MissingInformationFlowStrategy(),
                new UnauthorizedFlowStrategy(), new ExceptionalFlowStrategy()), new StepPhraser());
    }

    /**
     * Generates the feature of a requirement.
     *
     * @throws GenerationError if not a single complete scenario can be built
     */
    public GherkinFeature generate(RequirementModel model, GenerationOptions options) {
        String name = phraser.featureTitle(model);
        List<GherkinScenario> scenarios = new ArrayList<>();
        Set<List<String>> knownSteps = new HashSet<>();
        Set<String> knownTitles = new HashSet<>();
        GenerationError firstError = null;
        for (FlowStrategy strategy : strategies) {
            if (!options.isEnabled(strategy.type()) || !strategy.appliesTo(model)) {
                continue;
            }
            try {
                for (GherkinScenario s : strategy.buildScenarios(model, newBuilder().featureName(name), phraser)) {
                    // Two flows can lead to the same example, e.g. "below the limit" and "does not occur".
                    if (knownSteps.add(stepTexts(s))) {
                        scenarios.add(withUniqueTitle(s, knownTitles));
                    }
                }
            } catch (GenerationError e) {
                firstError = firstError == null ? e : firstError;
            }
        }
        if (scenarios.isEmpty()) {
            throw firstError != null ? firstError : new GenerationError(ErrorCode.INCOMPLETE_SCENARIO,
                    "Scenario Construction", model.sourceText(), "No scenario could be derived from the requirement.",
                    "State the trigger and the expected behavior more explicitly.", null);
        }
        return new GherkinFeature(name, model.featureDescription(), model.sourceId(), scenarios);
    }

    private ScenarioBuilder newBuilder() {
        return new ScenarioBuilder();
    }

    private List<String> stepTexts(GherkinScenario scenario) {
        return scenario.steps().stream().map(GherkinStep::text).collect(Collectors.toList());
    }

    private GherkinScenario withUniqueTitle(GherkinScenario scenario, Set<String> knownTitles) {
        String title = scenario.title();
        for (int n = 2; !knownTitles.add(title); n++) {
            title = scenario.title() + " (" + n + ")";
        }
        return new GherkinScenario(title, scenario.type(), scenario.steps());
    }
}
