package edu.cse443.gherkingen.app;

import edu.cse443.gherkingen.domain.AppSettings;
import edu.cse443.gherkingen.domain.GenerationOptions;

/** Facade for generation options and user settings (UC-10). */
public interface OptionsService {

    /** Returns the options for the next generation. */
    GenerationOptions getOptions();

    /** Stores the options. */
    void save(GenerationOptions options);

    /** Returns all settings. */
    AppSettings getSettings();

    /**
     * Stores all settings and switches history storage accordingly.
     *
     * @return a message for the user if history storage is unavailable, otherwise ""
     */
    String saveSettings(AppSettings settings);
}
