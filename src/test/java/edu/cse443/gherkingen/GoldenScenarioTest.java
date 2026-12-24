package edu.cse443.gherkingen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.cse443.gherkingen.domain.ErrorClass;
import edu.cse443.gherkingen.domain.ErrorCode;
import edu.cse443.gherkingen.domain.GenerationOptions;
import edu.cse443.gherkingen.domain.GherkinScenario;
import edu.cse443.gherkingen.domain.ProcessingError;
import edu.cse443.gherkingen.domain.ScenarioType;
import edu.cse443.gherkingen.domain.TraceLink;
import edu.cse443.gherkingen.output.GherkinTextFormatter;
import edu.cse443.gherkingen.pipeline.ProcessingContext;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

/** The scenarios of RAD Section 3.4.1 and further golden outputs. */
class GoldenScenarioTest {

    private static String gherkin(String text, GenerationOptions options) {
        ProcessingContext ctx = TestSupport.generate(text, options);
        assertNotNull(ctx.getFeature(), () -> String.valueOf(ctx.getErrors()));
        return new GherkinTextFormatter().format(ctx.getFeature());
    }

    @Test
    void generateLoginScenarios() {
        assertEquals(TestSupport.resource("golden/login.feature"),
                gherkin(TestSupport.LOGIN_STORY, GenerationOptions.defaults()));
    }

    @Test
    void accountLockoutWithBoundaries() {
        assertEquals(TestSupport.resource("golden/lockout.feature"),
                gherkin(TestSupport.LOCKOUT, GenerationOptions.defaults()));
        GherkinScenario first = TestSupport.generate(TestSupport.LOCKOUT).getFeature().scenarios().get(0);
        TraceLink link = first.steps().get(4).traceLinks().get(0);
        assertEquals("ConditionNode [CONSTRAINT]", link.nodeType());
        assertEquals("for 15 minutes", link.span().in(TestSupport.LOCKOUT));
    }

    @Test
    void incompleteRequirementFeedback() {
        ProcessingContext ctx = TestSupport.generate("When the user clicks Save, the system shall.");
        ProcessingError error = ctx.getErrors().get(0);
        assertEquals(ErrorCode.INCOMPLETE_EXPECTED_BEHAVIOR, error.code());
        assertEquals(ErrorClass.INPUT_ERROR, error.errorClass());
        assertEquals("Structural Validation", error.stageName());
        assertEquals("the system shall.", error.problematicInput());
        assertTrue(error.suggestedAction().contains("When the user clicks Save, the system shall store the document."));
        assertEquals(List.of("Syntax Validation", "Tokenization"), ctx.getCompletedStages());
        assertNull(ctx.getFeature());
    }

    @Test
    void complexRequirement() {
        assertEquals(TestSupport.resource("golden/payment.feature"), gherkin("While the user is logged in, when the "
                + "user submits the payment form, if the card is declined, then the shop shall display an error message "
                + "and keep the shopping cart.", GenerationOptions.defaults()));
    }

    @Test
    void disabled_flows_are_not_generated() {
        ProcessingContext normal = TestSupport.generate(TestSupport.LOGIN_STORY, GenerationOptions.normalOnly());
        assertEquals(1, normal.getFeature().scenarios().size());
        ProcessingContext all = TestSupport.generate(TestSupport.LOGIN_STORY, GenerationOptions.all());
        assertEquals(List.of(ScenarioType.NORMAL, ScenarioType.INVALID_INPUT, ScenarioType.MISSING_INFORMATION,
                ScenarioType.EXCEPTIONAL),
                all.getFeature().scenarios().stream().map(GherkinScenario::type).collect(Collectors.toList()));
        // The unwanted-behavior pattern always has two scenarios (FR-30).
        assertEquals(2, TestSupport.generate(TestSupport.LOCKOUT, GenerationOptions.normalOnly())
                .getFeature().scenarios().size());
    }

    @Test
    void boundary_values_follow_the_relation() {
        Set<String> steps = TestSupport.generate("If the uploaded file exceeds 10 MB, then the system shall reject the "
                + "file.").getFeature().scenarios().stream().filter(s -> s.type() == ScenarioType.BOUNDARY)
                .flatMap(s -> s.steps().stream()).map(s -> s.text()).collect(Collectors.toSet());
        assertEquals(Set.of("the system is in normal operation", "the uploaded file is exactly 10 MB",
                "the uploaded file is exactly 9 MB", "the system should not reject the file"), steps);
    }

    @Test
    void both_ends_of_a_range_are_tested() {
        List<String> values = TestSupport.generate("The system shall accept passwords of at least 8 and at most 20 "
                + "characters.").getFeature().scenarios().stream().filter(s -> s.type() == ScenarioType.BOUNDARY)
                .map(s -> s.steps().get(1).text() + " -> " + s.steps().get(2).text()).collect(Collectors.toList());
        assertEquals(4, values.size());
        assertTrue(values.get(1).contains("exactly 7 characters") && values.get(1).endsWith("outside the limit"));
        assertTrue(values.get(2).contains("exactly 20 characters") && values.get(2).endsWith("within the limit"));
    }

    @Test
    void contradiction_is_a_warning_that_does_not_stop_processing() {
        ProcessingContext ctx = TestSupport.generate(
                "While the door is open and the door is closed, the lift shall not move.");
        assertNotNull(ctx.getFeature());
        ProcessingError warning = ctx.getErrors().get(0);
        assertEquals(ErrorCode.CONSISTENCY_WARNING, warning.code());
        assertTrue(warning.reason().contains("the door is open") && warning.reason().contains("the door is closed"));
        assertEquals(List.of(), TestSupport.generate(
                "While the door is closed, when the door is opened, the lift shall stop.").getErrors());
    }

    @Test
    void unauthorized_flow_negates_the_login_state() {
        GherkinScenario s = TestSupport.generate("While the user is logged in, when the user opens the report, the "
                + "system shall display the report.").getFeature().scenarios().get(1);
        assertEquals(ScenarioType.UNAUTHORIZED, s.type());
        assertEquals("the user is not logged in", s.steps().get(0).text());
        assertEquals("the system should not display the report", s.steps().get(2).text());
    }
}
