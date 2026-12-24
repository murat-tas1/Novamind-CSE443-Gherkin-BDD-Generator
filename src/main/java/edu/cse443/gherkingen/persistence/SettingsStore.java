package edu.cse443.gherkingen.persistence;

import edu.cse443.gherkingen.domain.AppSettings;
import edu.cse443.gherkingen.domain.GenerationOptions;
import edu.cse443.gherkingen.domain.ScenarioType;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumSet;
import java.util.Properties;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;

/** Reads and writes the user settings as a properties file. */
public final class SettingsStore {

    private static final Logger LOG = Logger.getLogger(SettingsStore.class.getName());

    private final Path file;

    /** Creates a store for {@code file}. */
    public SettingsStore(Path file) {
        this.file = file;
    }

    /** Returns the stored settings; missing or invalid entries have their default values. */
    public AppSettings load() {
        Properties p = new Properties();
        if (Files.exists(file)) {
            try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                p.load(reader);
            } catch (IOException | IllegalArgumentException e) {
                LOG.log(Level.WARNING, "The settings could not be read; defaults are used", e);
                p.clear();
            }
        }
        AppSettings defaults = AppSettings.defaults();
        Set<ScenarioType> flows = EnumSet.noneOf(ScenarioType.class);
        for (ScenarioType type : ScenarioType.values()) {
            if (flag(p, "flow." + type.name(), defaults.options().isEnabled(type))) {
                flows.add(type);
            }
        }
        return new AppSettings(new GenerationOptions(flows), flag(p, "history.enabled", defaults.historyEnabled()),
                p.getProperty("folder.import", ""), p.getProperty("folder.export", ""),
                size(p, "window.width", defaults.windowWidth()), size(p, "window.height", defaults.windowHeight()));
    }

    /** Writes the settings; a failure is logged and otherwise ignored. */
    public void save(AppSettings settings) {
        Properties p = new Properties();
        for (ScenarioType type : ScenarioType.values()) {
            if (type != ScenarioType.NORMAL) {
                p.setProperty("flow." + type.name(), String.valueOf(settings.options().isEnabled(type)));
            }
        }
        p.setProperty("history.enabled", String.valueOf(settings.historyEnabled()));
        p.setProperty("folder.import", settings.lastImportFolder());
        p.setProperty("folder.export", settings.lastExportFolder());
        p.setProperty("window.width", String.valueOf(settings.windowWidth()));
        p.setProperty("window.height", String.valueOf(settings.windowHeight()));
        try {
            PrivateFiles.createFolder(file.toAbsolutePath().getParent());
            try (Writer writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
                p.store(writer, "Gherkin & BDD Scenario Generator");
            }
            PrivateFiles.restrictFile(file);
        } catch (IOException e) {
            LOG.log(Level.WARNING, "The settings could not be saved", e);
        }
    }

    private boolean flag(Properties p, String key, boolean fallback) {
        String value = p.getProperty(key, "").trim();
        return value.equals("true") || !value.equals("false") && fallback;
    }

    private double size(Properties p, String key, double fallback) {
        try {
            double value = Double.parseDouble(p.getProperty(key, ""));
            return value >= 600 && value <= 10_000 ? value : fallback;
        } catch (NumberFormatException e) {
            return fallback;
        }
    }
}
