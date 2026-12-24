package edu.cse443.gherkingen.persistence;

import edu.cse443.gherkingen.domain.GenerationRecord;
import edu.cse443.gherkingen.domain.RecordSummary;
import edu.cse443.gherkingen.domain.RequirementFormat;
import java.util.List;
import java.util.Optional;

/** Stores generation records. All methods may throw {@link PersistenceException}. */
public interface HistoryRepository extends AutoCloseable {

    /** Stores a record with everything that belongs to it in one transaction (FR-48). */
    void save(GenerationRecord record);

    /** Returns a record. */
    Optional<GenerationRecord> findById(String recordId);

    /**
     * Lists records, newest first (FR-49).
     *
     * @param query text to search for in requirement, feature name and collection name; empty for all
     * @param format format to filter by, or {@code null} for all
     */
    List<RecordSummary> search(String query, RequirementFormat format);

    /** Deletes a record with everything that belongs to it (FR-50). */
    void delete(String recordId);

    /** Returns the highest number used in a stored requirement identifier, or 0. */
    int highestRequirementNumber();

    @Override
    void close();
}
