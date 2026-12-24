package edu.cse443.gherkingen.pipeline;

import edu.cse443.gherkingen.generation.ScenarioGenerator;
import edu.cse443.gherkingen.parsing.FormatRegistry;
import edu.cse443.gherkingen.parsing.SyntaxTreeFactory;
import edu.cse443.gherkingen.parsing.Tokenizer;
import java.util.List;
import java.util.Objects;

/** Assembles the generation chain and the validation chain. */
public final class PipelineFactory {

    private final FormatRegistry registry;
    private final ScenarioGenerator generator;

    /** Creates the factory. */
    public PipelineFactory(FormatRegistry registry, ScenarioGenerator generator) {
        this.registry = Objects.requireNonNull(registry);
        this.generator = Objects.requireNonNull(generator);
    }

    /** Returns the chain with all five stages (FR-16). */
    public ProcessingPipeline createGenerationPipeline() {
        return validationStages("generation").append(new ScenarioConstructionStage(generator));
    }

    /** Returns the chain without scenario construction (FR-24). */
    public ProcessingPipeline createValidationPipeline() {
        return validationStages("validation");
    }

    private ProcessingPipeline validationStages(String name) {
        return new ProcessingPipeline(name)
                .append(new SyntaxValidationStage(registry))
                .append(new TokenizationStage(new Tokenizer()))
                .append(new StructuralValidationStage(registry, List.of(new MissingActorRule(),
                        new MissingBehaviorRule(), new MissingActionRule(), new ConsistencyRule())))
                .append(new SyntaxTreeConstructionStage(new SyntaxTreeFactory()));
    }
}
