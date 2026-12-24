package edu.cse443.gherkingen.output;

import io.cucumber.gherkin.GherkinParser;
import io.cucumber.messages.types.Envelope;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.stream.Collectors;

/** Checks generated text with the official Cucumber Gherkin parser (NFR-8). */
public final class GherkinOutputVerifier {

    /** Returns the messages of the parser; empty if {@code text} is valid Gherkin. */
    public List<String> verify(String text) {
        List<Envelope> envelopes = GherkinParser.builder().includeSource(false).includePickles(false).build()
                .parse("generated.feature", text.getBytes(StandardCharsets.UTF_8)).collect(Collectors.toList());
        List<String> errors = envelopes.stream().flatMap(e -> e.getParseError().stream())
                .map(e -> e.getMessage()).collect(Collectors.toList());
        boolean hasFeature = envelopes.stream().flatMap(e -> e.getGherkinDocument().stream())
                .anyMatch(d -> d.getFeature().isPresent());
        if (errors.isEmpty() && !hasFeature) {
            errors.add("The text contains no feature.");
        }
        return errors;
    }
}
