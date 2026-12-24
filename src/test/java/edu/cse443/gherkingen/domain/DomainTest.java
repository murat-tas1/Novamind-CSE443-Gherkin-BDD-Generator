package edu.cse443.gherkingen.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.cse443.gherkingen.TestSupport;
import java.util.List;
import org.junit.jupiter.api.Test;

class DomainTest {

    @Test
    void requirement_follows_the_state_machine() {
        Requirement r = TestSupport.requirement("text");
        assertThrows(IllegalStateException.class, () -> r.transitionTo(RequirementStatus.GENERATED));
        r.transitionTo(RequirementStatus.SUBMITTED);
        r.transitionTo(RequirementStatus.REJECTED);
        r.transitionTo(RequirementStatus.DRAFT);
        assertEquals(RequirementStatus.DRAFT, r.getStatus());
        assertTrue(RequirementStatus.GENERATED.canChangeTo(RequirementStatus.EXPORTED));
        assertTrue(RequirementStatus.EXPORTED.canChangeTo(RequirementStatus.DRAFT));
        assertFalse(RequirementStatus.SUBMITTED.canChangeTo(RequirementStatus.EXPORTED));
    }

    @Test
    void generated_objects_reject_incomplete_content() {
        assertThrows(IllegalArgumentException.class, () -> new GherkinStep(StepKeyword.WHEN, "x", 1, List.of()));
        assertThrows(IllegalArgumentException.class, () -> new GherkinFeature("x", "", "REQ-1", List.of()));
        assertThrows(IllegalArgumentException.class, () -> new TextSpan(3, 2));
    }

    @Test
    void results_are_immutable() {
        GherkinFeature f = TestSupport.generate(TestSupport.LOCKOUT).getFeature();
        assertThrows(UnsupportedOperationException.class, () -> f.scenarios().clear());
        assertThrows(UnsupportedOperationException.class, () -> f.scenarios().get(0).steps().clear());
    }

    @Test
    void ears_requirement_exposes_its_clauses() {
        EarsRequirement r = (EarsRequirement) TestSupport.generate(TestSupport.LOCKOUT).getRequirement();
        assertEquals("the user enters an invalid password three times", r.getClauses().get(ClauseKind.IF));
        assertEquals("EARS, unwanted behavior", r.describe());
        assertEquals("the authentication service", r.getClauses().get(ClauseKind.SYSTEM));
    }

    @Test
    void format_choices_are_values() {
        assertEquals(FormatChoice.EARS, FormatChoice.of(RequirementFormat.EARS));
        assertNotEquals(FormatChoice.EARS, FormatChoice.AUTO_DETECT);
        assertEquals("Auto-detect", FormatChoice.AUTO_DETECT.toString());
        assertEquals(FormatChoice.EARS.hashCode(), FormatChoice.of(RequirementFormat.EARS).hashCode());
    }
}
