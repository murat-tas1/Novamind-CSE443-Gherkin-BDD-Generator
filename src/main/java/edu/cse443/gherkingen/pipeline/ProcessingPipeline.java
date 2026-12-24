package edu.cse443.gherkingen.pipeline;

import edu.cse443.gherkingen.domain.GenerationOptions;
import edu.cse443.gherkingen.domain.Requirement;
import edu.cse443.gherkingen.domain.RequirementStatus;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** An ordered chain of processing stages. */
public final class ProcessingPipeline {

    private final String name;
    private ProcessingStage first;

    /** Creates an empty pipeline. */
    public ProcessingPipeline(String name) {
        this.name = Objects.requireNonNull(name);
    }

    /** Returns the name. */
    public String getName() {
        return name;
    }

    /** Adds a stage at the end of the chain (NFR-14). */
    public ProcessingPipeline append(ProcessingStage stage) {
        if (first == null) {
            first = stage;
        } else {
            ProcessingStage last = first;
            while (last.getNext() != null) {
                last = last.getNext();
            }
            last.setNext(stage);
        }
        return this;
    }

    /** Returns the names of all stages in order. */
    public List<String> stageNames() {
        List<String> names = new ArrayList<>();
        for (ProcessingStage stage = first; stage != null; stage = stage.getNext()) {
            names.add(stage.getStageName());
        }
        return names;
    }

    /** Runs the chain for one requirement; the result or the errors are in the returned context. */
    public ProcessingContext process(Requirement requirement, GenerationOptions options) {
        ProcessingContext ctx = new ProcessingContext(requirement, options);
        requirement.transitionTo(RequirementStatus.SUBMITTED);
        if (first != null) {
            first.handle(ctx);
        }
        return ctx;
    }
}
