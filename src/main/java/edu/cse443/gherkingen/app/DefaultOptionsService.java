package edu.cse443.gherkingen.app;

import edu.cse443.gherkingen.domain.AppSettings;
import edu.cse443.gherkingen.domain.GenerationOptions;
import edu.cse443.gherkingen.persistence.SettingsStore;
import java.util.function.Predicate;

/** Keeps the settings in memory and in the settings file. */
public final class DefaultOptionsService implements OptionsService {

    private final SettingsStore store;
    private final Predicate<Boolean> historySwitch;
    private AppSettings settings;

    /**
     * Creates the service with the stored settings.
     *
     * @param historySwitch enables or disables history storage and returns whether that succeeded
     */
    public DefaultOptionsService(SettingsStore store, Predicate<Boolean> historySwitch) {
        this.store = store;
        this.historySwitch = historySwitch;
        this.settings = store.load();
    }

    @Override
    public synchronized GenerationOptions getOptions() {
        return settings.options();
    }

    @Override
    public synchronized void save(GenerationOptions options) {
        settings = settings.withOptions(options);
        store.save(settings);
    }

    @Override
    public synchronized AppSettings getSettings() {
        return settings;
    }

    @Override
    public synchronized String saveSettings(AppSettings newSettings) {
        boolean historyChanged = newSettings.historyEnabled() != settings.historyEnabled();
        settings = newSettings;
        store.save(settings);
        return historyChanged && !historySwitch.test(newSettings.historyEnabled())
                ? "History storage is unavailable. See the log file for details." : "";
    }
}
