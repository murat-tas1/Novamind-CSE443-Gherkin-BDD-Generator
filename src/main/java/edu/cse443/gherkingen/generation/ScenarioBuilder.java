package edu.cse443.gherkingen.generation;

import edu.cse443.gherkingen.domain.ErrorCode;
import edu.cse443.gherkingen.domain.GenerationError;
import edu.cse443.gherkingen.domain.GherkinScenario;
import edu.cse443.gherkingen.domain.GherkinStep;
import edu.cse443.gherkingen.domain.ScenarioType;
import edu.cse443.gherkingen.domain.StepKeyword;
import edu.cse443.gherkingen.domain.SyntaxNode;
import edu.cse443.gherkingen.domain.TraceLink;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Builder that assembles one {@link GherkinScenario} step by step.
 *
 * <p>The builder keeps the order Given, When, Then; it writes a repeated step type as {@code And} (FR-29);
 * and it refuses to build a scenario without a When and a Then step (FR-34).
 */
public final class ScenarioBuilder {

    private static final String STAGE = "Scenario Construction";

    private String featureName = "";
    private String title = "";
    private ScenarioType type = ScenarioType.NORMAL;
    private final List<GherkinStep> steps = new ArrayList<>();
    private StepKeyword lastMainKeyword;

    /** Forgets everything except the feature name, so that the next scenario can be built. */
    public ScenarioBuilder reset() {
        title = "";
        type = ScenarioType.NORMAL;
        steps.clear();
        lastMainKeyword = null;
        return this;
    }

    /** Sets the name of the feature to which the scenario belongs. */
    public ScenarioBuilder featureName(String name) {
        featureName = name;
        return this;
    }

    /** Sets the title. */
    public ScenarioBuilder title(String text) {
        title = text;
        return this;
    }

    /** Sets the flow type. */
    public ScenarioBuilder type(ScenarioType value) {
        type = value;
        return this;
    }

    /** Adds a context step that was derived from {@code sources}. */
    public ScenarioBuilder given(String text, SyntaxNode... sources) {
        return main(StepKeyword.GIVEN, text, sources);
    }

    /** Adds an event or action step. */
    public ScenarioBuilder when(String text, SyntaxNode... sources) {
        return main(StepKeyword.WHEN, text, sources);
    }

    /** Adds a result step. */
    public ScenarioBuilder then(String text, SyntaxNode... sources) {
        return main(StepKeyword.THEN, text, sources);
    }

    /** Continues the previous step type. */
    public ScenarioBuilder and(String text, SyntaxNode... sources) {
        return continuation(StepKeyword.AND, text, sources);
    }

    /** Continues the previous step type with a contrast. */
    public ScenarioBuilder but(String text, SyntaxNode... sources) {
        return continuation(StepKeyword.BUT, text, sources);
    }

    /**
     * Returns the finished scenario.
     *
     * @throws GenerationError if the title, the When step or the Then step is missing
     */
    public GherkinScenario build() {
        if (title.isBlank()) {
            throw error("The scenario has no title.");
        }
        if (!contains(StepKeyword.WHEN)) {
            throw error("The scenario \"" + title + "\" has no When step.");
        }
        if (!contains(StepKeyword.THEN)) {
            throw error("The scenario \"" + title + "\" has no Then step.");
        }
        return new GherkinScenario(title, type, steps);
    }

    private ScenarioBuilder main(StepKeyword keyword, String text, SyntaxNode... sources) {
        if (lastMainKeyword != null && keyword.ordinal() < lastMainKeyword.ordinal()) {
            throw error("A " + keyword.text() + " step cannot follow a " + lastMainKeyword.text() + " step.");
        }
        StepKeyword written = keyword == lastMainKeyword ? StepKeyword.AND : keyword;
        lastMainKeyword = keyword;
        return add(written, text, sources);
    }

    private ScenarioBuilder continuation(StepKeyword keyword, String text, SyntaxNode... sources) {
        if (lastMainKeyword == null) {
            throw error("A scenario cannot start with " + keyword.text() + ".");
        }
        return add(keyword, text, sources);
    }

    private ScenarioBuilder add(StepKeyword keyword, String text, SyntaxNode... sources) {
        Set<TraceLink> links = new LinkedHashSet<>();
        for (SyntaxNode source : sources) {
            if (source != null) {
                links.add(TraceLink.to(source));
            }
        }
        if (links.isEmpty()) {
            throw error("The step \"" + text + "\" is not linked to the requirement.");
        }
        steps.add(new GherkinStep(keyword, text.replaceAll("\\s+", " ").trim(), steps.size() + 1,
                new ArrayList<>(links)));
        return this;
    }

    private boolean contains(StepKeyword keyword) {
        return steps.stream().anyMatch(s -> s.keyword() == keyword);
    }

    private GenerationError error(String reason) {
        return new GenerationError(ErrorCode.INCOMPLETE_SCENARIO, STAGE,
                featureName.isBlank() ? title : featureName, reason,
                "State the trigger and the expected behavior of the requirement more explicitly.", null);
    }
}
