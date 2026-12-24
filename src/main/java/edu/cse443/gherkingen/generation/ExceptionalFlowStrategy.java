package edu.cse443.gherkingen.generation;

import edu.cse443.gherkingen.domain.ActionNode;
import edu.cse443.gherkingen.domain.ConditionKind;
import edu.cse443.gherkingen.domain.GherkinScenario;
import edu.cse443.gherkingen.domain.RequirementModel;
import edu.cse443.gherkingen.domain.ScenarioType;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/** An operation that depends on storage, a network or another system fails (FR-31). */
public final class ExceptionalFlowStrategy extends AbstractFlowStrategy {

    private static final Set<String> CAN_FAIL = Set.of("save", "store", "send", "load", "upload", "download",
            "import", "export", "retrieve", "fetch", "process", "synchronize", "pay", "transfer", "connect", "print",
            "publish", "backup", "back", "deliver", "submit", "register", "book", "order", "create", "update",
            "delete", "record", "generate", "search", "log", "sign", "reserve", "purchase", "buy", "receive");

    /** Creates the strategy. */
    public ExceptionalFlowStrategy() {
        super(ScenarioType.EXCEPTIONAL);
    }

    @Override
    public boolean appliesTo(RequirementModel m) {
        return m.conditions(ConditionKind.UNWANTED_CONDITION).isEmpty() && failing(m).isPresent();
    }

    private Optional<ActionNode> failing(RequirementModel m) {
        boolean negative = m.expectedBehaviors().stream().anyMatch(e -> StepPhraser.isNegative(e.getResponse()));
        return negative ? Optional.empty()
                : m.actions().stream().filter(a -> CAN_FAIL.contains(a.getVerb())).findFirst();
    }

    @Override
    public List<GherkinScenario> buildScenarios(RequirementModel m, ScenarioBuilder b, StepPhraser p) {
        ActionNode action = failing(m).orElseThrow();
        b.reset().type(type()).title("Failure to " + action.phrase() + " is reported");
        givenContext(m, b, p);
        whenEvent(m, b, p);
        b.when("an unexpected failure occurs before the operation is completed", action);
        b.then("the user should be informed that the operation could not be completed", action);
        return List.of(b.build());
    }
}
