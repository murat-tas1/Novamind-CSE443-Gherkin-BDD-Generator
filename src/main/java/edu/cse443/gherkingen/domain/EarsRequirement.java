package edu.cse443.gherkingen.domain;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** An EARS sentence with its pattern and clauses. */
public final class EarsRequirement extends Requirement {

    private final EarsPattern pattern;
    private final List<Clause> clauses;

    /** Creates the parsed form of {@code source}; identifier, text, time and state are taken over. */
    public EarsRequirement(Requirement source, EarsPattern pattern, List<Clause> clauses) {
        super(source.getId(), source.getRawText(), RequirementFormat.EARS, source.getSubmittedAt(),
                source.getStatus());
        this.pattern = Objects.requireNonNull(pattern);
        this.clauses = List.copyOf(clauses);
    }

    /** Returns the EARS pattern. */
    public EarsPattern getPattern() {
        return pattern;
    }

    /** Returns all clauses in the order of the sentence. */
    public List<Clause> clauseList() {
        return clauses;
    }

    /** Returns the text of each kind of clause; repeated clauses are joined with "and". */
    public Map<ClauseKind, String> getClauses() {
        Map<ClauseKind, String> result = new EnumMap<>(ClauseKind.class);
        for (Clause clause : clauses) {
            result.merge(clause.kind(), clause.text(), (a, b) -> a + " and " + b);
        }
        return result;
    }

    @Override
    public String describe() {
        return "EARS, " + pattern.displayName();
    }
}
