package edu.cse443.gherkingen.persistence;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.util.List;
import java.util.Properties;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.sqlite.JDBC;

/** Owns the SQLite connection, the schema and transactions. */
public final class DatabaseManager {

    /** Work that uses the connection. */
    @FunctionalInterface
    public interface SqlWork {
        /** Runs the statements. */
        void run(Connection connection) throws SQLException;
    }

    private static final Logger LOG = Logger.getLogger(DatabaseManager.class.getName());

    /** Migration scripts; the script at index n leads to schema version n + 1. */
    private static final List<List<String>> MIGRATIONS = List.of(List.of(
            "CREATE TABLE requirement_format (format_id INTEGER PRIMARY KEY, name TEXT NOT NULL UNIQUE, "
                    + "syntax_description TEXT NOT NULL)",
            "CREATE TABLE requirement_set (set_id TEXT PRIMARY KEY, name TEXT NOT NULL, "
                    + "source_file_name TEXT NOT NULL, imported_at TEXT NOT NULL)",
            "CREATE TABLE requirement (requirement_id TEXT PRIMARY KEY, "
                    + "set_id TEXT REFERENCES requirement_set(set_id) ON DELETE SET NULL, "
                    + "format_id INTEGER REFERENCES requirement_format(format_id), raw_text TEXT NOT NULL, "
                    + "ears_pattern TEXT, status TEXT NOT NULL, submitted_at TEXT NOT NULL)",
            "CREATE TABLE processing_error (error_id INTEGER PRIMARY KEY, requirement_id TEXT NOT NULL "
                    + "REFERENCES requirement(requirement_id) ON DELETE CASCADE, error_class TEXT NOT NULL, "
                    + "error_code TEXT NOT NULL, stage_name TEXT NOT NULL, problematic_input TEXT NOT NULL, "
                    + "reason TEXT NOT NULL, suggested_action TEXT NOT NULL, occurred_at TEXT NOT NULL)",
            "CREATE TABLE generation_record (record_id TEXT PRIMARY KEY, requirement_id TEXT NOT NULL "
                    + "REFERENCES requirement(requirement_id) ON DELETE CASCADE, generated_at TEXT NOT NULL, "
                    + "options_json TEXT NOT NULL, syntax_tree_json TEXT NOT NULL, gherkin_text TEXT NOT NULL, "
                    + "app_version TEXT NOT NULL)",
            "CREATE TABLE gherkin_feature (feature_id INTEGER PRIMARY KEY, record_id TEXT NOT NULL "
                    + "REFERENCES generation_record(record_id) ON DELETE CASCADE, name TEXT NOT NULL, "
                    + "description TEXT NOT NULL)",
            "CREATE TABLE gherkin_scenario (scenario_id INTEGER PRIMARY KEY, feature_id INTEGER NOT NULL "
                    + "REFERENCES gherkin_feature(feature_id) ON DELETE CASCADE, position INTEGER NOT NULL, "
                    + "title TEXT NOT NULL, scenario_type TEXT NOT NULL)",
            "CREATE TABLE gherkin_step (step_id INTEGER PRIMARY KEY, scenario_id INTEGER NOT NULL "
                    + "REFERENCES gherkin_scenario(scenario_id) ON DELETE CASCADE, position INTEGER NOT NULL, "
                    + "keyword TEXT NOT NULL, text TEXT NOT NULL)",
            "CREATE TABLE trace_link (step_id INTEGER NOT NULL REFERENCES gherkin_step(step_id) ON DELETE CASCADE, "
                    + "node_id TEXT NOT NULL, node_type TEXT NOT NULL, span_start INTEGER NOT NULL, "
                    + "span_end INTEGER NOT NULL, PRIMARY KEY (step_id, node_id))",
            "CREATE INDEX idx_record_generated_at ON generation_record(generated_at)",
            "CREATE INDEX idx_record_requirement ON generation_record(requirement_id)",
            "CREATE INDEX idx_requirement_format ON requirement(format_id)",
            "CREATE INDEX idx_requirement_set ON requirement(set_id)",
            "CREATE INDEX idx_error_requirement ON processing_error(requirement_id)",
            "CREATE INDEX idx_feature_record ON gherkin_feature(record_id)",
            "CREATE INDEX idx_scenario_feature ON gherkin_scenario(feature_id)",
            "CREATE INDEX idx_step_scenario ON gherkin_step(scenario_id)"));

    private final Path dbFile;
    private Connection connection;
    private int schemaVersion;
    private boolean recovered;

    /** Creates a manager for {@code dbFile}; call {@link #open()} before use. */
    public DatabaseManager(Path dbFile) {
        this.dbFile = dbFile.toAbsolutePath();
    }

    /**
     * Opens the database, checks its integrity and applies missing migrations. A damaged file is renamed to
     * {@code history.db.bak} and replaced by an empty database.
     *
     * @throws PersistenceException if no database can be opened
     */
    public synchronized void open() {
        try {
            PrivateFiles.createFolder(dbFile.getParent());
            try {
                connect();
            } catch (SQLException e) {
                if (!Files.exists(dbFile)) {
                    throw e;
                }
                LOG.log(Level.WARNING, "The history database is damaged and will be replaced", e);
                close();
                moveAside();
                connect();
                recovered = true;
            }
            PrivateFiles.restrictFile(dbFile);
        } catch (SQLException | IOException e) {
            close();
            throw new PersistenceException("The history database cannot be opened", e);
        }
    }

    private void connect() throws SQLException {
        connection = JDBC.createConnection(JDBC.PREFIX + dbFile, new Properties());
        try (Statement st = connection.createStatement()) {
            try (ResultSet rs = st.executeQuery("PRAGMA integrity_check")) {
                if (!rs.next() || !"ok".equalsIgnoreCase(rs.getString(1))) {
                    throw new SQLException("The integrity check failed");
                }
            }
            st.execute("PRAGMA journal_mode = WAL");
            st.execute("PRAGMA busy_timeout = 2000");
            st.execute("PRAGMA foreign_keys = ON");
        }
        migrate();
    }

    private void moveAside() throws IOException {
        Files.move(dbFile, dbFile.resolveSibling(dbFile.getFileName() + ".bak"), StandardCopyOption.REPLACE_EXISTING);
        Files.deleteIfExists(dbFile.resolveSibling(dbFile.getFileName() + "-wal"));
        Files.deleteIfExists(dbFile.resolveSibling(dbFile.getFileName() + "-shm"));
    }

    /** Applies the migration scripts that are newer than the version of the file. */
    public synchronized void migrate() throws SQLException {
        try (Statement st = connection.createStatement()) {
            st.execute("CREATE TABLE IF NOT EXISTS schema_version (version INTEGER PRIMARY KEY, "
                    + "applied_at TEXT NOT NULL)");
            try (ResultSet rs = st.executeQuery("SELECT COALESCE(MAX(version), 0) FROM schema_version")) {
                schemaVersion = rs.next() ? rs.getInt(1) : 0;
            }
        }
        while (schemaVersion < MIGRATIONS.size()) {
            int next = schemaVersion + 1;
            inTransaction(c -> {
                try (Statement st = c.createStatement()) {
                    for (String sql : MIGRATIONS.get(next - 1)) {
                        st.execute(sql);
                    }
                }
                try (PreparedStatement ps = c.prepareStatement("INSERT INTO schema_version VALUES (?, ?)")) {
                    ps.setInt(1, next);
                    ps.setString(2, Instant.now().toString());
                    ps.executeUpdate();
                }
            });
            schemaVersion = next;
        }
    }

    /** Runs {@code work} in one transaction; nothing is stored if it fails. */
    public synchronized void inTransaction(SqlWork work) throws SQLException {
        requireOpen();
        connection.setAutoCommit(false);
        try {
            work.run(connection);
            connection.commit();
        } catch (SQLException | RuntimeException e) {
            connection.rollback();
            throw e;
        } finally {
            connection.setAutoCommit(true);
        }
    }

    /** Runs reading {@code work}. */
    public synchronized void read(SqlWork work) throws SQLException {
        requireOpen();
        work.run(connection);
    }

    private void requireOpen() throws SQLException {
        if (connection == null) {
            throw new SQLException("The database is closed");
        }
    }

    /** Returns the schema version of the open database. */
    public synchronized int getSchemaVersion() {
        return schemaVersion;
    }

    /** Returns whether a damaged database was replaced while opening. */
    public synchronized boolean wasRecovered() {
        return recovered;
    }

    /** Closes the connection. */
    public synchronized void close() {
        if (connection != null) {
            try {
                connection.close();
            } catch (SQLException e) {
                LOG.log(Level.WARNING, "The database could not be closed", e);
            }
            connection = null;
        }
    }
}
