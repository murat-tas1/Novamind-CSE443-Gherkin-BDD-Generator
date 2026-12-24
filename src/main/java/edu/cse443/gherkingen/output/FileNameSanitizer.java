package edu.cse443.gherkingen.output;

import java.util.Locale;

/** Derives safe file names from feature names. */
public final class FileNameSanitizer {

    private static final int MAX_LENGTH = 60;

    /**
     * Returns a lower-case file name without extension. Only letters, digits, "-" and "_" remain, so the
     * name can never leave the chosen folder.
     */
    public String toFileName(String featureName) {
        String name = featureName.replaceAll("[^\\p{L}\\p{N} _-]", "").trim().replaceAll("\\s+", "_")
                .toLowerCase(Locale.ENGLISH);
        if (name.length() > MAX_LENGTH) {
            int cut = name.lastIndexOf('_', MAX_LENGTH);
            name = name.substring(0, cut > MAX_LENGTH / 2 ? cut : MAX_LENGTH);
        }
        if (name.isEmpty()) {
            return "feature";
        }
        return name.matches("con|prn|aux|nul|com\\d|lpt\\d") ? name + "_feature" : name;
    }
}
