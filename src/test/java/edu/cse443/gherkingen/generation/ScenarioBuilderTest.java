package edu.cse443.gherkingen.generation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.cse443.gherkingen.domain.ActorNode;
import edu.cse443.gherkingen.domain.GenerationError;
import edu.cse443.gherkingen.domain.GherkinScenario;
import edu.cse443.gherkingen.domain.ScenarioType;
import edu.cse443.gherkingen.domain.StepKeyword;
import edu.cse443.gherkingen.domain.SyntaxNode;
import edu.cse443.gherkingen.domain.TextSpan;
import java.util.List;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

/** Tests the state machine of the builder (RAD Figure 8). */
class ScenarioBuilderTest {

    private final SyntaxNode node = new ActorNode("n1", new TextSpan(0, 4), "user", false);
    private final ScenarioBuilder builder = new ScenarioBuilder().featureName("Feature").title("Title");

    @Test
    void repeated_step_types_become_and() {
        GherkinScenario s = builder.type(ScenarioType.BOUNDARY).given("a", node).given("b", node).when("c", node)
                .and("d", node).then("e", node).then("f", node).but("g", node).build();
        assertEquals(List.of(StepKeyword.GIVEN, StepKeyword.AND, StepKeyword.WHEN, StepKeyword.AND, StepKeyword.THEN,
                StepKeyword.AND, StepKeyword.BUT), s.steps().stream().map(x -> x.keyword()).collect(Collectors.toList()));
        assertEquals(7, s.steps().get(6).position());
        assertEquals(ScenarioType.BOUNDARY, s.type());
    }

    @Test
    void refuses_incomplete_scenarios() {
        assertThrows(GenerationError.class, () -> builder.build());
        builder.given("a", node);
        assertTrue(assertThrows(GenerationError.class, builder::build).reason().contains("When"));
        builder.when("b", node);
        assertTrue(assertThrows(GenerationError.class, builder::build).reason().contains("Then"));
        assertEquals(3, builder.then("c", node).build().steps().size());
        assertThrows(GenerationError.class, () -> new ScenarioBuilder().when("a", node).then("b", node).build());
    }

    @Test
    void refuses_wrong_order_and_untraced_steps() {
        assertThrows(GenerationError.class, () -> builder.and("a", node));
        builder.when("a", node);
        assertThrows(GenerationError.class, () -> builder.given("b", node));
        assertThrows(GenerationError.class, () -> builder.when("c"));
    }

    @Test
    void reset_starts_a_new_scenario() {
        builder.when("a", node).then("b", node).build();
        assertThrows(GenerationError.class, () -> builder.reset().build());
        assertEquals(2, builder.title("Next").when("a", node).then("b", node).build().steps().size());
    }
}
