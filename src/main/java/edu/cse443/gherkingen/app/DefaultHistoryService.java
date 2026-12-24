package edu.cse443.gherkingen.app;

import edu.cse443.gherkingen.domain.GenerationRecord;
import edu.cse443.gherkingen.domain.RecordSummary;
import edu.cse443.gherkingen.domain.RequirementFormat;
import edu.cse443.gherkingen.persistence.HistoryRepository;
import edu.cse443.gherkingen.persistence.NullHistoryRepository;
import edu.cse443.gherkingen.persistence.PersistenceException;
import java.util.List;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Uses the history repository and switches to {@link NullHistoryRepository} when storage is disabled, cannot
 * be opened or fails repeatedly.
 */
public final class DefaultHistoryService implements HistoryService {

    private static final Logger LOG = Logger.getLogger(DefaultHistoryService.class.getName());
    private static final int MAX_FAILURES = 3;

    private final Supplier<HistoryRepository> opener;
    private HistoryRepository repository = new NullHistoryRepository();
    private int failures;

    /** Creates a disabled service; {@code opener} opens the repository when storage is enabled. */
    public DefaultHistoryService(Supplier<HistoryRepository> opener) {
        this.opener = opener;
    }

    /**
     * Enables or disables storage.
     *
     * @return whether the requested state was reached
     */
    public synchronized boolean setEnabled(boolean enabled) {
        if (enabled == isEnabled()) {
            return true;
        }
        repository.close();
        repository = new NullHistoryRepository();
        failures = 0;
        if (enabled) {
            try {
                repository = opener.get();
            } catch (PersistenceException e) {
                LOG.log(Level.WARNING, "History storage is unavailable", e);
                return false;
            }
        }
        return true;
    }

    @Override
    public synchronized boolean isEnabled() {
        return !(repository instanceof NullHistoryRepository);
    }

    /**
     * Stores a record if storage is enabled.
     *
     * @return a message for the user if the record was not saved, otherwise ""
     */
    synchronized String record(GenerationRecord record) {
        try {
            repository.save(record);
            failures = 0;
            return "";
        } catch (PersistenceException e) {
            LOG.log(Level.WARNING, "A record was not saved", e);
            failures++;
            if (failures < MAX_FAILURES) {
                return "The result could not be saved in the history.";
            }
            repository.close();
            repository = new NullHistoryRepository();
            return "The history failed repeatedly and is switched off for this session.";
        }
    }

    /** Returns the highest stored requirement number. */
    synchronized int highestRequirementNumber() {
        return repository.highestRequirementNumber();
    }

    @Override
    public synchronized List<RecordSummary> search(String query, RequirementFormat format) {
        return call(() -> repository.search(query, format), "The history could not be read.");
    }

    @Override
    public synchronized GenerationRecord load(String recordId) {
        return call(() -> repository.findById(recordId), "The record could not be read.")
                .orElseThrow(() -> new IllegalStateException("The record no longer exists."));
    }

    @Override
    public synchronized void delete(String recordId) {
        call(() -> {
            repository.delete(recordId);
            return true;
        }, "The record could not be deleted.");
    }

    private <T> T call(Supplier<T> work, String message) {
        try {
            return work.get();
        } catch (PersistenceException e) {
            LOG.log(Level.WARNING, message, e);
            throw new IllegalStateException(message, e);
        }
    }

    /** Closes the repository. */
    synchronized void close() {
        repository.close();
        repository = new NullHistoryRepository();
    }
}
