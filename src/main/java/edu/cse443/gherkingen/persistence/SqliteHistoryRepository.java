package edu.cse443.gherkingen.persistence;

import edu.cse443.gherkingen.domain.EarsPattern;
import edu.cse443.gherkingen.domain.ErrorClass;
import edu.cse443.gherkingen.domain.ErrorCode;
import edu.cse443.gherkingen.domain.GenerationError;
import edu.cse443.gherkingen.domain.GenerationRecord;
import edu.cse443.gherkingen.domain.GherkinFeature;
import edu.cse443.gherkingen.domain.GherkinScenario;
import edu.cse443.gherkingen.domain.GherkinStep;
import edu.cse443.gherkingen.domain.InputError;
import edu.cse443.gherkingen.domain.ProcessingError;
import edu.cse443.gherkingen.domain.RecordSummary;
import edu.cse443.gherkingen.domain.RequirementFormat;
import edu.cse443.gherkingen.domain.RequirementStatus;
import edu.cse443.gherkingen.domain.ScenarioType;
import edu.cse443.gherkingen.domain.StepKeyword;
import edu.cse443.gherkingen.domain.TextSpan;
import edu.cse443.gherkingen.domain.TraceLink;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Stores generation records in SQLite. All values are bound parameters of prepared statements. */
public final class SqliteHistoryRepository implements HistoryRepository {

    private static final String APP_VERSION = "1.0.0";

    private static final String INSERT_FORMAT =
            "INSERT OR IGNORE INTO requirement_format (name, syntax_description) VALUES (?, ?)";
    private static final String INSERT_SET = "INSERT OR IGNORE INTO requirement_set VALUES (?, ?, ?, ?)";
    private static final String INSERT_REQUIREMENT = "INSERT INTO requirement VALUES (?, ?, "
            + "(SELECT format_id FROM requirement_format WHERE name = ?), ?, ?, ?, ?)";
    private static final String INSERT_ERROR = "INSERT INTO processing_error (requirement_id, error_class, error_code, "
            + "stage_name, problematic_input, reason, suggested_action, occurred_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
    private static final String INSERT_RECORD = "INSERT INTO generation_record VALUES (?, ?, ?, ?, ?, ?, ?)";
    private static final String INSERT_FEATURE =
            "INSERT INTO gherkin_feature (record_id, name, description) VALUES (?, ?, ?)";
    private static final String INSERT_SCENARIO =
            "INSERT INTO gherkin_scenario (feature_id, position, title, scenario_type) VALUES (?, ?, ?, ?)";
    private static final String INSERT_STEP =
            "INSERT INTO gherkin_step (scenario_id, position, keyword, text) VALUES (?, ?, ?, ?)";
    private static final String INSERT_LINK = "INSERT INTO trace_link VALUES (?, ?, ?, ?, ?)";

    private static final String SEARCH = "SELECT g.record_id, g.generated_at, r.requirement_id, r.raw_text, "
            + "f.name AS format_name, s.name AS set_name, "
            + "(SELECT name FROM gherkin_feature x WHERE x.record_id = g.record_id ORDER BY feature_id LIMIT 1) "
            + "AS feature_name, (SELECT COUNT(*) FROM gherkin_scenario c JOIN gherkin_feature y "
            + "ON y.feature_id = c.feature_id WHERE y.record_id = g.record_id) AS scenario_count "
            + "FROM generation_record g JOIN requirement r ON r.requirement_id = g.requirement_id "
            + "LEFT JOIN requirement_format f ON f.format_id = r.format_id "
            + "LEFT JOIN requirement_set s ON s.set_id = r.set_id "
            + "WHERE (r.raw_text LIKE ? ESCAPE '\\' OR feature_name LIKE ? ESCAPE '\\' OR s.name LIKE ? ESCAPE '\\' "
            + "OR r.requirement_id LIKE ? ESCAPE '\\') AND (? IS NULL OR f.name = ?) "
            + "ORDER BY g.generated_at DESC, r.requirement_id DESC";
    private static final String FIND = "SELECT g.*, r.raw_text, r.ears_pattern, r.submitted_at, r.set_id, "
            + "f.name AS format_name, f.syntax_description, s.name AS set_name FROM generation_record g "
            + "JOIN requirement r ON r.requirement_id = g.requirement_id "
            + "LEFT JOIN requirement_format f ON f.format_id = r.format_id "
            + "LEFT JOIN requirement_set s ON s.set_id = r.set_id WHERE g.record_id = ?";
    private static final String FEATURES =
            "SELECT feature_id, name, description FROM gherkin_feature WHERE record_id = ? ORDER BY feature_id";
    private static final String SCENARIOS =
            "SELECT scenario_id, title, scenario_type FROM gherkin_scenario WHERE feature_id = ? ORDER BY position";
    private static final String STEPS =
            "SELECT step_id, position, keyword, text FROM gherkin_step WHERE scenario_id = ? ORDER BY position";
    private static final String LINKS =
            "SELECT node_id, node_type, span_start, span_end FROM trace_link WHERE step_id = ? ORDER BY rowid";
    private static final String ERRORS = "SELECT * FROM processing_error WHERE requirement_id = ? ORDER BY error_id";
    private static final String DELETE_RECORD = "DELETE FROM generation_record WHERE record_id = ?";
    private static final String DELETE_UNUSED_REQUIREMENTS = "DELETE FROM requirement WHERE NOT EXISTS "
            + "(SELECT 1 FROM generation_record g WHERE g.requirement_id = requirement.requirement_id)";
    private static final String DELETE_UNUSED_SETS = "DELETE FROM requirement_set WHERE NOT EXISTS "
            + "(SELECT 1 FROM requirement r WHERE r.set_id = requirement_set.set_id)";
    private static final String HIGHEST =
            "SELECT COALESCE(MAX(CAST(SUBSTR(requirement_id, 5) AS INTEGER)), 0) FROM requirement";

    private final DatabaseManager db;
    private final RecordMapper mapper;

    /** Creates a repository on an open database. */
    public SqliteHistoryRepository(DatabaseManager db, RecordMapper mapper) {
        this.db = db;
        this.mapper = mapper;
    }

    @Override
    public void save(GenerationRecord r) {
        try {
            db.inTransaction(c -> {
                insert(c, INSERT_FORMAT, r.format().name(), r.format().syntaxDescription());
                if (r.collectionId() != null) {
                    insert(c, INSERT_SET, r.collectionId(), r.collectionName(), r.collectionName(),
                            r.generatedAt().toString());
                }
                insert(c, INSERT_REQUIREMENT, r.requirementId(), r.collectionId(), r.format().name(),
                        r.requirementText(), r.earsPattern() == null ? null : r.earsPattern().name(),
                        RequirementStatus.GENERATED.name(), r.submittedAt().toString());
                for (ProcessingError e : r.warnings()) {
                    insert(c, INSERT_ERROR, r.requirementId(), e.errorClass().name(), e.code().name(), e.stageName(),
                            e.problematicInput(), e.reason(), e.suggestedAction(), r.generatedAt().toString());
                }
                insert(c, INSERT_RECORD, r.recordId(), r.requirementId(), r.generatedAt().toString(),
                        mapper.optionsToJson(r.options()), mapper.treeToJson(r.syntaxTree()), r.gherkinText(),
                        APP_VERSION);
                for (GherkinFeature feature : r.features()) {
                    insertFeature(c, r.recordId(), feature);
                }
            });
        } catch (SQLException e) {
            throw new PersistenceException("The record could not be saved", e);
        }
    }

    private void insertFeature(Connection c, String recordId, GherkinFeature feature) throws SQLException {
        long featureId = insert(c, INSERT_FEATURE, recordId, feature.name(), feature.description());
        int position = 1;
        for (GherkinScenario scenario : feature.scenarios()) {
            long scenarioId = insert(c, INSERT_SCENARIO, featureId, position++, scenario.title(),
                    scenario.type().name());
            for (GherkinStep step : scenario.steps()) {
                long stepId = insert(c, INSERT_STEP, scenarioId, step.position(), step.keyword().name(), step.text());
                for (TraceLink link : step.traceLinks()) {
                    insert(c, INSERT_LINK, stepId, link.nodeId(), link.nodeType(), link.span().start(),
                            link.span().end());
                }
            }
        }
    }

    private long insert(Connection c, String sql, Object... values) throws SQLException {
        try (PreparedStatement ps = prepare(c, sql, values)) {
            ps.executeUpdate();
        }
        try (Statement st = c.createStatement(); ResultSet rs = st.executeQuery("SELECT last_insert_rowid()")) {
            return rs.next() ? rs.getLong(1) : 0;
        }
    }

    private PreparedStatement prepare(Connection c, String sql, Object... values) throws SQLException {
        PreparedStatement ps = c.prepareStatement(sql);
        for (int i = 0; i < values.length; i++) {
            ps.setObject(i + 1, values[i]);
        }
        return ps;
    }

    @Override
    public Optional<GenerationRecord> findById(String recordId) {
        List<GenerationRecord> result = new ArrayList<>();
        try {
            db.read(c -> {
                try (PreparedStatement ps = prepare(c, FIND, recordId); ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        result.add(readRecord(c, rs));
                    }
                }
            });
        } catch (SQLException | RuntimeException e) {
            throw new PersistenceException("The record could not be read", e);
        }
        return result.stream().findFirst();
    }

    private GenerationRecord readRecord(Connection c, ResultSet rs) throws SQLException {
        String requirementId = rs.getString("requirement_id");
        String pattern = rs.getString("ears_pattern");
        return new GenerationRecord(rs.getString("record_id"), Instant.parse(rs.getString("generated_at")),
                requirementId, rs.getString("raw_text"),
                formatOf(rs.getString("format_name"), rs.getString("syntax_description")),
                pattern == null ? null : EarsPattern.valueOf(pattern), Instant.parse(rs.getString("submitted_at")),
                mapper.optionsFromJson(rs.getString("options_json")),
                mapper.treeFromJson(rs.getString("syntax_tree_json")),
                readFeatures(c, rs.getString("record_id"), requirementId), rs.getString("gherkin_text"),
                readErrors(c, requirementId), rs.getString("set_id"), rs.getString("set_name"));
    }

    private RequirementFormat formatOf(String name, String syntaxDescription) {
        for (RequirementFormat known : List.of(RequirementFormat.EARS, RequirementFormat.USER_STORY)) {
            if (known.name().equals(name)) {
                return known;
            }
        }
        return new RequirementFormat(name, name, syntaxDescription);
    }

    private List<GherkinFeature> readFeatures(Connection c, String recordId, String requirementId)
            throws SQLException {
        List<GherkinFeature> result = new ArrayList<>();
        try (PreparedStatement ps = prepare(c, FEATURES, recordId); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                result.add(new GherkinFeature(rs.getString("name"), rs.getString("description"), requirementId,
                        readScenarios(c, rs.getLong("feature_id"))));
            }
        }
        return result;
    }

    private List<GherkinScenario> readScenarios(Connection c, long featureId) throws SQLException {
        List<GherkinScenario> result = new ArrayList<>();
        try (PreparedStatement ps = prepare(c, SCENARIOS, featureId); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                result.add(new GherkinScenario(rs.getString("title"),
                        ScenarioType.valueOf(rs.getString("scenario_type")), readSteps(c, rs.getLong("scenario_id"))));
            }
        }
        return result;
    }

    private List<GherkinStep> readSteps(Connection c, long scenarioId) throws SQLException {
        List<GherkinStep> result = new ArrayList<>();
        try (PreparedStatement ps = prepare(c, STEPS, scenarioId); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                result.add(new GherkinStep(StepKeyword.valueOf(rs.getString("keyword")), rs.getString("text"),
                        rs.getInt("position"), readLinks(c, rs.getLong("step_id"))));
            }
        }
        return result;
    }

    private List<TraceLink> readLinks(Connection c, long stepId) throws SQLException {
        List<TraceLink> result = new ArrayList<>();
        try (PreparedStatement ps = prepare(c, LINKS, stepId); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                result.add(new TraceLink(rs.getString("node_id"), rs.getString("node_type"),
                        new TextSpan(rs.getInt("span_start"), rs.getInt("span_end"))));
            }
        }
        return result;
    }

    private List<ProcessingError> readErrors(Connection c, String requirementId) throws SQLException {
        List<ProcessingError> result = new ArrayList<>();
        try (PreparedStatement ps = prepare(c, ERRORS, requirementId); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                ErrorCode code = ErrorCode.valueOf(rs.getString("error_code"));
                String stage = rs.getString("stage_name");
                String input = rs.getString("problematic_input");
                String reason = rs.getString("reason");
                String action = rs.getString("suggested_action");
                result.add(ErrorClass.valueOf(rs.getString("error_class")) == ErrorClass.INPUT_ERROR
                        ? new InputError(code, stage, input, reason, action)
                        : new GenerationError(code, stage, input, reason, action, null));
            }
        }
        return result;
    }

    @Override
    public List<RecordSummary> search(String query, RequirementFormat format) {
        String text = query == null ? "" : query.trim();
        String like = "%" + text.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
        String formatName = format == null ? null : format.name();
        List<RecordSummary> result = new ArrayList<>();
        try {
            db.read(c -> {
                try (PreparedStatement ps = prepare(c, SEARCH, like, like, like, like, formatName, formatName);
                        ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        String name = rs.getString("format_name");
                        result.add(new RecordSummary(rs.getString("record_id"),
                                Instant.parse(rs.getString("generated_at")), rs.getString("requirement_id"),
                                rs.getString("raw_text"), formatOf(name, "").displayName(),
                                rs.getString("feature_name"), rs.getInt("scenario_count"), rs.getString("set_name")));
                    }
                }
            });
        } catch (SQLException e) {
            throw new PersistenceException("The history could not be searched", e);
        }
        return result;
    }

    @Override
    public void delete(String recordId) {
        try {
            db.inTransaction(c -> {
                insert(c, DELETE_RECORD, recordId);
                insert(c, DELETE_UNUSED_REQUIREMENTS);
                insert(c, DELETE_UNUSED_SETS);
            });
        } catch (SQLException e) {
            throw new PersistenceException("The record could not be deleted", e);
        }
    }

    @Override
    public int highestRequirementNumber() {
        int[] result = new int[1];
        try {
            db.read(c -> {
                try (Statement st = c.createStatement(); ResultSet rs = st.executeQuery(HIGHEST)) {
                    result[0] = rs.next() ? rs.getInt(1) : 0;
                }
            });
        } catch (SQLException e) {
            throw new PersistenceException("The history could not be read", e);
        }
        return result[0];
    }

    @Override
    public void close() {
        db.close();
    }
}
