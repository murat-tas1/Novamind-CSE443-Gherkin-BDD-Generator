package edu.cse443.gherkingen.pipeline;

import edu.cse443.gherkingen.domain.ErrorClass;
import edu.cse443.gherkingen.domain.ErrorCode;
import edu.cse443.gherkingen.domain.GenerationError;
import edu.cse443.gherkingen.domain.ProcessingError;
import edu.cse443.gherkingen.domain.RequirementStatus;
import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Handler in the Chain of Responsibility. Each stage handles one concern and passes the requirement on
 * only if it succeeded (FR-17, FR-18).
 */
public abstract class ProcessingStage {

    private static final Logger LOG = Logger.getLogger(ProcessingStage.class.getName());

    /** Name shown to the user. */
    protected final String stageName;

    private ProcessingStage next;

    /** Creates a stage. */
    protected ProcessingStage(String stageName) {
        this.stageName = Objects.requireNonNull(stageName);
    }

    /** Sets the successor and returns it, so that calls can be chained. */
    public ProcessingStage setNext(ProcessingStage stage) {
        this.next = stage;
        return stage;
    }

    /** Returns the successor or {@code null}. */
    ProcessingStage getNext() {
        return next;
    }

    /** Returns the name of the stage. */
    public String getStageName() {
        return stageName;
    }

    /**
     * Template method: runs this stage and forwards to the next one. No exception leaves this method;
     * unexpected faults become a {@link GenerationError} (FR-45).
     */
    public final void handle(ProcessingContext ctx) {
        boolean successful;
        try {
            successful = process(ctx);
        } catch (ProcessingError e) {
            fail(ctx, e);
            return;
        } catch (RuntimeException e) {
            LOG.log(Level.SEVERE, "Unexpected fault in stage " + stageName + " for "
                    + ctx.getRequirement().getId(), e);
            fail(ctx, new GenerationError(ErrorCode.INTERNAL_FAULT, stageName, ctx.getRequirement().getRawText(),
                    "The scenarios could not be constructed because of an internal fault.",
                    "Your text was kept. Try to phrase the requirement differently and report the problem to the "
                            + "development team.", e));
            return;
        }
        if (successful) {
            ctx.stageCompleted(stageName);
            if (next != null) {
                next.handle(ctx);
            }
        }
    }

    /**
     * Performs the work of this stage.
     *
     * @return whether the requirement may be passed on
     */
    protected abstract boolean process(ProcessingContext ctx);

    /** Reports an error and marks the requirement as rejected or failed. */
    protected final void fail(ProcessingContext ctx, ProcessingError error) {
        ctx.addError(error);
        RequirementStatus target = error.errorClass() == ErrorClass.INPUT_ERROR
                ? RequirementStatus.REJECTED : RequirementStatus.FAILED;
        if (ctx.getRequirement().getStatus().canChangeTo(target)) {
            ctx.getRequirement().transitionTo(target);
        }
    }
}
