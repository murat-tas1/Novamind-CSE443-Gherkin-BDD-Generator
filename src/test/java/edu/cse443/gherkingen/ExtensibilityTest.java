package edu.cse443.gherkingen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.cse443.gherkingen.domain.ActionNode;
import edu.cse443.gherkingen.domain.ActorNode;
import edu.cse443.gherkingen.domain.ErrorCode;
import edu.cse443.gherkingen.domain.ExpectedBehaviorNode;
import edu.cse443.gherkingen.domain.GenerationOptions;
import edu.cse443.gherkingen.domain.GherkinFeature;
import edu.cse443.gherkingen.domain.GherkinScenario;
import edu.cse443.gherkingen.domain.InputError;
import edu.cse443.gherkingen.domain.Requirement;
import edu.cse443.gherkingen.domain.RequirementFormat;
import edu.cse443.gherkingen.domain.RequirementModel;
import edu.cse443.gherkingen.domain.TextSpan;
import edu.cse443.gherkingen.domain.TriggerNode;
import edu.cse443.gherkingen.generation.ScenarioGenerator;
import edu.cse443.gherkingen.output.ScenarioFormatter;
import edu.cse443.gherkingen.parsing.FormatAdapter;
import edu.cse443.gherkingen.parsing.FormatHandler;
import edu.cse443.gherkingen.parsing.FormatRegistry;
import edu.cse443.gherkingen.parsing.Token;
import edu.cse443.gherkingen.pipeline.PipelineFactory;
import edu.cse443.gherkingen.pipeline.ProcessingContext;
import edu.cse443.gherkingen.pipeline.ProcessingStage;
import edu.cse443.gherkingen.pipeline.StructuralValidationStage;
import edu.cse443.gherkingen.pipeline.ValidationRule;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

/** Adds a third format, a stage, a rule and an output format without changing existing classes (O-5). */
class ExtensibilityTest {

    private static final RequirementFormat RULE =
            new RequirementFormat("RULE", "Business rule", "ON <event> DO <system>: <response>");

    /** A third format: "ON the order is paid DO shop: print the receipt". */
    private static final class RuleHandler implements FormatHandler, FormatAdapter {
        private final Pattern template = Pattern.compile("^ON (.+) DO ([\\w ]+): (\\w+) (.+)$");

        @Override
        public RequirementFormat format() {
            return RULE;
        }

        @Override
        public boolean matches(String text) {
            return template.matcher(text).matches();
        }

        @Override
        public List<InputError> checkSyntax(String text) {
            return List.of();
        }

        @Override
        public Requirement parse(Requirement requirement, List<Token> tokens) {
            return requirement;
        }

        @Override
        public FormatAdapter adapter() {
            return this;
        }

        @Override
        public RequirementModel adapt(Requirement r) {
            Matcher m = template.matcher(r.getRawText());
            m.matches();
            TextSpan response = new TextSpan(m.start(3), m.end(4));
            return RequirementModel.draft(r)
                    .add(new ActorNode("n1", new TextSpan(m.start(2), m.end(2)), m.group(2), true))
                    .add(new TriggerNode("n2", new TextSpan(m.start(1), m.end(1)), m.group(1)))
                    .add(new ActionNode("n3", response, m.group(3), m.group(4)))
                    .add(new ExpectedBehaviorNode("n4", response, m.group(3) + " " + m.group(4))).build();
        }
    }

    @Test
    void third_requirement_format() {
        FormatRegistry registry = TestSupport.registry();
        registry.register(new RuleHandler());
        ProcessingContext ctx = new PipelineFactory(registry, ScenarioGenerator.standard()).createGenerationPipeline()
                .process(TestSupport.requirement("ON the order is paid DO shop: print the receipt"),
                        GenerationOptions.defaults());
        assertEquals(RULE, ctx.getFormat());
        GherkinScenario scenario = ctx.getFeature().scenarios().get(0);
        assertEquals("Receipt is printed when the order is paid", scenario.title());
        assertEquals("shop should print the receipt", scenario.steps().get(2).text());
    }

    @Test
    void additional_stage() {
        StringBuilder seen = new StringBuilder();
        ProcessingStage audit = new ProcessingStage("Audit") {
            @Override
            protected boolean process(ProcessingContext ctx) {
                seen.append(ctx.getFeature().name());
                return true;
            }
        };
        ProcessingContext ctx = TestSupport.factory().createGenerationPipeline().append(audit)
                .process(TestSupport.requirement(TestSupport.LOCKOUT), GenerationOptions.defaults());
        assertEquals("Lock the user account", seen.toString());
        assertEquals("Audit", ctx.getCompletedStages().get(5));
    }

    @Test
    void additional_validation_rule() {
        ValidationRule noPasswords = m -> m.sourceText().contains("password") ? Optional.of(new InputError(
                ErrorCode.SYNTAX_ERROR, ValidationRule.STAGE, "password", "not allowed", "use a passkey"))
                : Optional.empty();
        StructuralValidationStage stage = new StructuralValidationStage(TestSupport.registry(), List.of(noPasswords));
        assertEquals("Structural Validation", stage.getStageName());
        assertTrue(noPasswords.check(TestSupport.generate(TestSupport.LOCKOUT).getModel()).isPresent());
    }

    @Test
    void additional_output_format() {
        ScenarioFormatter markdown = new ScenarioFormatter() {
            @Override
            public String format(GherkinFeature f) {
                return "# " + f.name();
            }

            @Override
            public String fileExtension() {
                return ".md";
            }
        };
        assertEquals("# Lock the user account", markdown.format(TestSupport.generate(TestSupport.LOCKOUT).getFeature()));
    }
}
