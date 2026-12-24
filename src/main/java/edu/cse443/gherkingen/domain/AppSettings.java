package edu.cse443.gherkingen.domain;

import java.util.Objects;

/**
 * User settings kept between sessions.
 *
 * @param options enabled alternative flows
 * @param historyEnabled whether generations are stored
 * @param lastImportFolder folder of the last import; may be empty
 * @param lastExportFolder folder of the last export; may be empty
 * @param windowWidth width of the main window
 * @param windowHeight height of the main window
 */
public record AppSettings(GenerationOptions options, boolean historyEnabled, String lastImportFolder,
        String lastExportFolder, double windowWidth, double windowHeight) {

    /** Checks for missing values. */
    public AppSettings {
        Objects.requireNonNull(options);
        Objects.requireNonNull(lastImportFolder);
        Objects.requireNonNull(lastExportFolder);
    }

    /** Returns the default settings. */
    public static AppSettings defaults() {
        return new AppSettings(GenerationOptions.defaults(), true, "", "", 1180, 760);
    }

    /** Returns a copy with other options. */
    public AppSettings withOptions(GenerationOptions value) {
        return new AppSettings(value, historyEnabled, lastImportFolder, lastExportFolder, windowWidth, windowHeight);
    }

    /** Returns a copy with history storage switched on or off. */
    public AppSettings withHistoryEnabled(boolean value) {
        return new AppSettings(options, value, lastImportFolder, lastExportFolder, windowWidth, windowHeight);
    }

    /** Returns a copy with another import folder. */
    public AppSettings withLastImportFolder(String value) {
        return new AppSettings(options, historyEnabled, value, lastExportFolder, windowWidth, windowHeight);
    }

    /** Returns a copy with another export folder. */
    public AppSettings withLastExportFolder(String value) {
        return new AppSettings(options, historyEnabled, lastImportFolder, value, windowWidth, windowHeight);
    }

    /** Returns a copy with another window size. */
    public AppSettings withWindowSize(double width, double height) {
        return new AppSettings(options, historyEnabled, lastImportFolder, lastExportFolder, width, height);
    }
}
