package edu.cse443.gherkingen.pipeline;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.cse443.gherkingen.TestSupport;
import edu.cse443.gherkingen.domain.ErrorClass;
import edu.cse443.gherkingen.domain.ErrorCode;
import edu.cse443.gherkingen.domain.GenerationOptions;
import edu.cse443.gherkingen.domain.ProcessingError;
import edu.cse443.gherkingen.domain.RequirementStatus;
import edu.cse443.gherkingen.generation.ScenarioGenerator;
import edu.cse443.gherkingen.generation.StepPhraser;
import java.util.List;
import org.junit.jupiter.api.Test;

class PipelineTest {

    @Test
    void generation_chain_has_five_ordered_stages() {
        assertEquals(List.of("Syntax Validation", "Tokenization", "Structural Validation", "Syntax Tree Construction",
                "Scenario Construction"), TestSupport.factory().createGenerationPipeline().stageNames());
    }

    @Test
    void validation_chain_does_not_generate_scenarios() {
        ProcessingPipeline validation = TestSupport.factory().createValidationPipeline();
        assertEquals(4, validation.stageNames().size());
        ProcessingContext ctx = validation.process(TestSupport.requirement(TestSupport.LOCKOUT),
                GenerationOptions.defaults());
        assertFalse(ctx.hasErrors());
        assertNotNull(ctx.getModel().root());
        assertNull(ctx.getFeature());
        assertEquals(TestSupport.LOCKOUT, ctx.getRequirement().getRawText());
    }

    @Test
    void failing_stage_stops_the_chain() {
        ProcessingContext ctx = TestSupport.generate("Login should be fast and nice.");
        assertEquals(List.of(), ctx.getCompletedStages());
        assertEquals(1, ctx.getErrors().size());
        assertTrue(ctx.getTokens().isEmpty());
    }

    @Test
    void unexpected_fault_becomes_a_generation_error() {
        IllegalStateException fault = new IllegalStateException("bug");
        ProcessingStage broken = new ProcessingStage("Broken") {
            @Override
            protected boolean process(ProcessingContext ctx) {
                throw fault;
            }
        };
        ProcessingContext ctx = new ProcessingPipeline("test").append(broken)
                .process(TestSupport.requirement("text"), GenerationOptions.defaults());
        ProcessingError error = ctx.getErrors().get(0);
        assertEquals(ErrorClass.GENERATION_ERROR, error.errorClass());
        assertEquals(ErrorCode.INTERNAL_FAULT, error.code());
        assertSame(fault, error.getCause());
        assertFalse(error.reason().contains("bug"));
        assertEquals(RequirementStatus.FAILED, ctx.getRequirement().getStatus());
    }

    @Test
    void generator_without_result_fails_the_requirement() {
        ProcessingContext ctx = new PipelineFactory(TestSupport.registry(),
                new ScenarioGenerator(List.of(), new StepPhraser())).createGenerationPipeline()
                .process(TestSupport.requirement(TestSupport.LOCKOUT), GenerationOptions.defaults());
        assertEquals(ErrorCode.INCOMPLETE_SCENARIO, ctx.getErrors().get(0).code());
        assertEquals(RequirementStatus.FAILED, ctx.getRequirement().getStatus());
    }

    @Test
    void empty_and_oversized_paragraphs_are_input_errors() {
        assertEquals(ErrorCode.EMPTY_REQUIREMENT, TestSupport.generate(" ").getErrors().get(0).code());
        assertEquals(ErrorCode.REQUIREMENT_TOO_LONG,
                TestSupport.generate("The system shall " + "x".repeat(10_000)).getErrors().get(0).code());
    }
}
