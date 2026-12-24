package edu.cse443.gherkingen.input;

import java.util.ArrayList;
import java.util.List;

/** Splits the text of a collection into requirements at blank lines. */
public final class RequirementSplitter {

    /**
     * Returns the paragraphs of {@code text}. Lines that start with {@code #} are comments and are
     * skipped; line breaks inside a paragraph become spaces.
     */
    public List<String> split(String text) {
        List<String> result = new ArrayList<>();
        StringBuilder paragraph = new StringBuilder();
        for (String line : text.split("\\R", -1)) {
            String trimmed = line.strip();
            if (trimmed.isEmpty()) {
                flush(paragraph, result);
            } else if (!trimmed.startsWith("#")) {
                paragraph.append(paragraph.length() == 0 ? "" : " ").append(trimmed);
            }
        }
        flush(paragraph, result);
        return result;
    }

    private void flush(StringBuilder paragraph, List<String> result) {
        if (paragraph.length() > 0) {
            result.add(paragraph.toString());
            paragraph.setLength(0);
        }
    }
}
