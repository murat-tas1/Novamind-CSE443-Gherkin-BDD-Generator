package edu.cse443.gherkingen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTimeout;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.cse443.gherkingen.domain.ConditionKind;
import edu.cse443.gherkingen.domain.EarsPattern;
import edu.cse443.gherkingen.domain.EarsRequirement;
import edu.cse443.gherkingen.domain.GenerationOptions;
import edu.cse443.gherkingen.domain.GherkinScenario;
import edu.cse443.gherkingen.domain.GherkinStep;
import edu.cse443.gherkingen.domain.ProcessingError;
import edu.cse443.gherkingen.domain.RequirementStatus;
import edu.cse443.gherkingen.domain.ScenarioType;
import edu.cse443.gherkingen.domain.StepKeyword;
import edu.cse443.gherkingen.domain.TraceLink;
import edu.cse443.gherkingen.input.RequirementSplitter;
import edu.cse443.gherkingen.output.GherkinOutputVerifier;
import edu.cse443.gherkingen.output.GherkinTextFormatter;
import edu.cse443.gherkingen.pipeline.ProcessingContext;
import java.time.Duration;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

/** Checks the success criteria O-1 to O-4 of the RAD with the reference sets. */
class ReferenceSetTest {

    private static final List<String> VALID = new RequirementSplitter().split(TestSupport.resource("reference-valid.txt"));

    @Test
    void every_valid_requirement_gives_scenarios_that_cucumber_accepts() {
        assertEquals(40, VALID.size());
        GherkinOutputVerifier verifier = new GherkinOutputVerifier();
        Set<EarsPattern> patterns = EnumSet.noneOf(EarsPattern.class);
        for (String text : VALID) {
            ProcessingContext ctx = TestSupport.generate(text, GenerationOptions.all());
            assertEquals(List.of(), ctx.getErrors(), text);
            assertNotNull(ctx.getFeature(), text);
            assertEquals(RequirementStatus.GENERATED, ctx.getRequirement().getStatus());
            assertEquals(5, ctx.getCompletedStages().size());
            String gherkin = new GherkinTextFormatter().format(ctx.getFeature());
            assertEquals(List.of(), verifier.verify(gherkin), gherkin);
            if (ctx.getRequirement() instanceof EarsRequirement) {
                patterns.add(((EarsRequirement) ctx.getRequirement()).getPattern());
            }
        }
        assertEquals(EnumSet.allOf(EarsPattern.class), patterns);
    }

    @Test
    void every_scenario_is_complete_and_every_step_is_traced_to_the_text() {
        for (String text : VALID) {
            ProcessingContext ctx = TestSupport.generate(text, GenerationOptions.all());
            Set<String> titles = new HashSet<>();
            for (GherkinScenario scenario : ctx.getFeature().scenarios()) {
                assertTrue(titles.add(scenario.title()), "duplicate title " + scenario.title());
                assertEquals(StepKeyword.GIVEN, scenario.steps().get(0).keyword(), text);
                assertTrue(scenario.steps().stream().anyMatch(s -> s.keyword() == StepKeyword.WHEN));
                assertTrue(scenario.steps().stream().anyMatch(s -> s.keyword() == StepKeyword.THEN));
                for (GherkinStep step : scenario.steps()) {
                    assertFalse(step.traceLinks().isEmpty());
                    for (TraceLink link : step.traceLinks()) {
                        assertFalse(link.span().isEmpty(), text + " / " + step.text());
                        assertTrue(link.span().end() <= text.length());
                    }
                }
            }
        }
    }

    @Test
    void unwanted_behavior_and_numeric_limits_give_a_non_normal_scenario() {
        for (String text : VALID) {
            ProcessingContext ctx = TestSupport.generate(text);
            boolean unwanted = !ctx.getModel().conditions(ConditionKind.UNWANTED_CONDITION).isEmpty();
            // Intervals ("every 24 hours") and durations ("for 15 minutes") of a response are not limits.
            boolean limit = Pattern.compile("(?i)exceeds|reaches|below|at most|up to|three|within|for 10 minutes")
                    .matcher(text).find();
            if (unwanted || limit) {
                assertTrue(ctx.getFeature().scenarios().stream().anyMatch(s -> s.type() != ScenarioType.NORMAL), text);
            }
        }
    }

    @Test
    void every_defective_requirement_is_explained() {
        Matcher m = Pattern.compile("(?m)^# ([A-Z_]+)\\R(.+)$").matcher(TestSupport.resource("reference-defective.txt"));
        int count = 0;
        while (m.find()) {
            count++;
            ProcessingContext ctx = TestSupport.generate(m.group(2));
            assertTrue(ctx.hasErrors(), m.group(2));
            ProcessingError error = ctx.getErrors().get(0);
            assertEquals(m.group(1), error.code().name(), m.group(2));
            assertFalse(error.stageName().isBlank());
            assertFalse(error.problematicInput().isBlank());
            assertFalse(error.reason().isBlank());
            assertFalse(error.suggestedAction().isBlank());
            assertEquals(RequirementStatus.REJECTED, ctx.getRequirement().getStatus());
            assertEquals(null, ctx.getFeature());
        }
        assertEquals(20, count);
    }

    @Test
    void output_is_identical_for_identical_input_in_every_locale() {
        GherkinTextFormatter formatter = new GherkinTextFormatter();
        Locale original = Locale.getDefault();
        try {
            for (String text : VALID) {
                Locale.setDefault(Locale.US);
                String first = formatter.format(TestSupport.generate(text, GenerationOptions.all()).getFeature());
                // Turkish has a dotless lower-case i, which breaks careless case conversions.
                Locale.setDefault(new Locale("tr", "TR"));
                assertEquals(first, formatter.format(TestSupport.generate(text, GenerationOptions.all()).getFeature()));
            }
        } finally {
            Locale.setDefault(original);
        }
    }

    @Test
    void one_hundred_requirements_take_less_than_ten_seconds() {
        assertTimeout(Duration.ofSeconds(10), () -> {
            for (int i = 0; i < 100; i++) {
                new GherkinTextFormatter().format(TestSupport.generate(VALID.get(i % VALID.size())).getFeature());
            }
        });
    }
}
