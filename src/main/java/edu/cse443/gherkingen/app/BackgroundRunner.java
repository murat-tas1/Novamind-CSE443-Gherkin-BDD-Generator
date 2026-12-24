package edu.cse443.gherkingen.app;

import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import javafx.concurrent.Task;

/** The single background thread "generation-worker" that runs processing, file and database work. */
public final class BackgroundRunner {

    private final ExecutorService executor = Executors.newSingleThreadExecutor(r -> {
        Thread thread = new Thread(r, "generation-worker");
        thread.setDaemon(true);
        return thread;
    });

    /** Runs {@code work} in the background; its result arrives through the callbacks of the task. */
    public <T> Task<T> run(Callable<T> work) {
        Task<T> task = new Task<>() {
            @Override
            protected T call() throws Exception {
                return work.call();
            }
        };
        return submit(task);
    }

    <T extends Task<?>> T submit(T task) {
        executor.execute(task);
        return task;
    }

    /** Runs {@code last} after the pending work, then ends the thread; waits at most two seconds. */
    void shutdown(Runnable last) {
        executor.execute(last);
        executor.shutdown();
        try {
            if (!executor.awaitTermination(2, TimeUnit.SECONDS)) {
                executor.shutdownNow();
            }
        } catch (InterruptedException e) {
            executor.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }
}
