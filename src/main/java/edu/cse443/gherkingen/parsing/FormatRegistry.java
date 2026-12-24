package edu.cse443.gherkingen.parsing;

import edu.cse443.gherkingen.domain.RequirementFormat;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** Holds the installed format handlers and detects the format of a requirement. */
public final class FormatRegistry {

    private final Map<RequirementFormat, FormatHandler> handlers = new LinkedHashMap<>();

    /** Installs a handler; this is the only step needed to activate a new format (NFR-13). */
    public void register(FormatHandler handler) {
        handlers.put(handler.format(), handler);
    }

    /**
     * Returns the handler of {@code format}.
     *
     * @throws IllegalArgumentException if the format is not installed
     */
    public FormatHandler handlerFor(RequirementFormat format) {
        FormatHandler handler = handlers.get(format);
        if (handler == null) {
            throw new IllegalArgumentException("No handler for the format " + format);
        }
        return handler;
    }

    /** Returns the first registered format whose keywords match {@code text}. */
    public Optional<RequirementFormat> detect(String text) {
        return handlers.values().stream().filter(h -> h.matches(text)).map(FormatHandler::format).findFirst();
    }

    /** Returns the installed formats in registration order. */
    public Set<RequirementFormat> supportedFormats() {
        return Collections.unmodifiableSet(new LinkedHashSet<>(handlers.keySet()));
    }
}
