package edu.cse443.gherkingen.app;

import java.util.function.BooleanSupplier;
import javafx.concurrent.Task;

/** Background import of a collection that can be stopped without losing the results produced so far. */
public final class CollectionTask extends Task<CollectionResult> {

    /** Receives the progress. */
    @FunctionalInterface
    interface Progress {
        void update(int done, int total);
    }

    /** The import itself. */
    @FunctionalInterface
    interface Work {
        CollectionResult run(Progress progress, BooleanSupplier stopped);
    }

    private final Work work;
    private volatile boolean stopped;

    CollectionTask(Work work) {
        this.work = work;
    }

    /** Asks the import to end after the current requirement; the task then succeeds with a partial result. */
    public void stop() {
        stopped = true;
    }

    @Override
    protected CollectionResult call() {
        return work.run((done, total) -> {
            updateProgress(done, total);
            updateMessage("Processed " + done + " of " + total + " requirements");
        }, () -> stopped || isCancelled());
    }
}
