package edu.cse443.gherkingen.generation;

import edu.cse443.gherkingen.domain.GherkinScenario;
import edu.cse443.gherkingen.domain.RequirementModel;
import edu.cse443.gherkingen.domain.ScenarioType;
import java.util.List;

/** Strategy that creates the scenarios of one kind of flow. */
public interface FlowStrategy {

    /** Returns the type that must be enabled in the options for this strategy to run. */
    ScenarioType type();

    /** Returns whether the requirement contains what this flow needs. */
    boolean appliesTo(RequirementModel model);

    /** Directs {@code builder} to construct the scenarios of this flow. */
    List<GherkinScenario> buildScenarios(RequirementModel model, ScenarioBuilder builder, StepPhraser phraser);
}
