package edu.cse443.gherkingen.app;

import edu.cse443.gherkingen.persistence.PrivateFiles;
import java.io.IOException;
import java.nio.file.Path;
import java.util.logging.FileHandler;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.logging.SimpleFormatter;

/** Writes the application log to rotating files (5 files of 1 MB). */
final class LoggingConfigurator {

    private static final Logger ROOT = Logger.getLogger("edu.cse443.gherkingen");

    private FileHandler handler;

    /** Starts logging to {@code folder}; without a writable folder only the console is used. */
    void start(Path folder) {
        try {
            PrivateFiles.createFolder(folder);
            String pattern = folder.resolve("app.log").toString().replace("%", "%%") + (".%g");
            handler = new FileHandler(pattern, 1_000_000, 5, true);
            handler.setFormatter(new SimpleFormatter());
            handler.setEncoding("UTF-8");
            ROOT.addHandler(handler);
        } catch (IOException e) {
            ROOT.log(Level.WARNING, "The log file cannot be written", e);
        }
    }

    void stop() {
        if (handler != null) {
            ROOT.removeHandler(handler);
            handler.close();
            handler = null;
        }
    }
}
