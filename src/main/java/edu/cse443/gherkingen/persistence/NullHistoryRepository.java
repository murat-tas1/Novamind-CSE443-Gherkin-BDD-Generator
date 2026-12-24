package edu.cse443.gherkingen.persistence;

import edu.cse443.gherkingen.domain.GenerationRecord;
import edu.cse443.gherkingen.domain.RecordSummary;
import edu.cse443.gherkingen.domain.RequirementFormat;
import java.util.List;
import java.util.Optional;

/** Null object used while history storage is disabled or unavailable. */
public final class NullHistoryRepository implements HistoryRepository {

    @Override
    public void save(GenerationRecord record) {
        // Nothing is stored.
    }

    @Override
    public Optional<GenerationRecord> findById(String recordId) {
        return Optional.empty();
    }

    @Override
    public List<RecordSummary> search(String query, RequirementFormat format) {
        return List.of();
    }

    @Override
    public void delete(String recordId) {
        // Nothing is stored.
    }

    @Override
    public int highestRequirementNumber() {
        return 0;
    }

    @Override
    public void close() {
        // Nothing is open.
    }
}
