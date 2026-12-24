package edu.cse443.gherkingen.generation;

import edu.cse443.gherkingen.domain.ActionNode;
import edu.cse443.gherkingen.domain.ConditionKind;
import edu.cse443.gherkingen.domain.ConditionNode;
import edu.cse443.gherkingen.domain.GherkinScenario;
import edu.cse443.gherkingen.domain.RequirementModel;
import edu.cse443.gherkingen.domain.ScenarioType;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

/** The actor lacks the role or the login that the requirement asks for (FR-31). */
public final class UnauthorizedFlowStrategy extends AbstractFlowStrategy {

    private static final Pattern PRIVILEGED_ROLE = Pattern.compile(
            "\\b(admin|administrator|manager|moderator|supervisor|librarian|owner|operator|authori[sz]ed)\\b",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern AUTHORIZED_STATE = Pattern.compile(
            "\\b(logged in|signed in|authenticated|authori[sz]ed|has (?:the )?(?:permission|access|\\S+ role))\\b",
            Pattern.CASE_INSENSITIVE);

    /** Creates the strategy. */
    public UnauthorizedFlowStrategy() {
        super(ScenarioType.UNAUTHORIZED);
    }

    @Override
    public boolean appliesTo(RequirementModel m) {
        boolean privilegedAction = m.expectedBehaviors().isEmpty()
                && PRIVILEGED_ROLE.matcher(m.actor().getName()).find();
        return privilegedAction || authorization(m).isPresent();
    }

    private Optional<ConditionNode> authorization(RequirementModel m) {
        return m.conditions(ConditionKind.UNWANTED_CONDITION).isEmpty() ? contextConditions(m).stream()
                .filter(c -> AUTHORIZED_STATE.matcher(c.getExpression()).find()
                        && !c.getExpression().contains(" not "))
                .findFirst() : Optional.empty();
    }

    @Override
    public List<GherkinScenario> buildScenarios(RequirementModel m, ScenarioBuilder b, StepPhraser p) {
        String refusal = "the user should be informed that the operation is not permitted";
        Optional<ConditionNode> state = authorization(m);
        if (state.isPresent()) {
            String negated = p.negate(p.context(state.get()));
            b.reset().type(type()).title(p.responseTitle(m, true) + " when " + negated);
            givenContext(m, b, p, state.get(), negated);
            whenEvent(m, b, p);
            thenNotExpected(m, b, p);
        } else {
            ActionNode action = m.actions().get(0);
            b.reset().type(type()).title(p.operationName(action.getVerb(), action.getObject())
                    + " is refused without the role " + m.actor().getName());
            b.given(p.negate(p.context(m.actor())), m.actor());
            b.when("the user tries to " + action.phrase(), action);
            b.then(refusal, m.actor(), action);
            b.but("the operation should not be performed", action);
        }
        return List.of(b.build());
    }
}
