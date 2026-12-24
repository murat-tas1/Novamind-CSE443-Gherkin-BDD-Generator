package edu.cse443.gherkingen.app;

import edu.cse443.gherkingen.domain.GenerationRecord;
import edu.cse443.gherkingen.domain.RecordSummary;
import edu.cse443.gherkingen.domain.RequirementFormat;
import java.util.List;

/** Facade for the generation history (UC-9). Failures are reported as {@link IllegalStateException}. */
public interface HistoryService {

    /** Returns whether records are stored. */
    boolean isEnabled();

    /** Lists matching records, newest first; {@code format} may be {@code null}. */
    List<RecordSummary> search(String query, RequirementFormat format);

    /** Returns a stored record. */
    GenerationRecord load(String recordId);

    /** Deletes a record. */
    void delete(String recordId);
}
