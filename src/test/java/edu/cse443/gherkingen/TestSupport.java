package edu.cse443.gherkingen;

import edu.cse443.gherkingen.domain.FormatChoice;
import edu.cse443.gherkingen.domain.GenerationOptions;
import edu.cse443.gherkingen.domain.Requirement;
import edu.cse443.gherkingen.domain.SubmittedRequirement;
import edu.cse443.gherkingen.generation.ScenarioGenerator;
import edu.cse443.gherkingen.parsing.EarsFormatHandler;
import edu.cse443.gherkingen.parsing.FormatRegistry;
import edu.cse443.gherkingen.parsing.UserStoryFormatHandler;
import edu.cse443.gherkingen.pipeline.PipelineFactory;
import edu.cse443.gherkingen.pipeline.ProcessingContext;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;

/** Objects shared by several tests. */
public final class TestSupport {

    public static final String LOGIN_STORY = "As a registered user, I want to log in with my e-mail and password, "
            + "so that I can access my dashboard.";
    public static final String LOCKOUT = "If the user enters an invalid password three times, then the "
            + "authentication service shall lock the user account for 15 minutes.";

    private TestSupport() {
    }

    public static FormatRegistry registry() {
        FormatRegistry registry = new FormatRegistry();
        registry.register(new UserStoryFormatHandler());
        registry.register(new EarsFormatHandler());
        return registry;
    }

    public static PipelineFactory factory() {
        return new PipelineFactory(registry(), ScenarioGenerator.standard());
    }

    public static Requirement requirement(String text) {
        return new SubmittedRequirement("REQ-0001", text, FormatChoice.AUTO_DETECT, Instant.EPOCH);
    }

    public static ProcessingContext generate(String text, GenerationOptions options) {
        return factory().createGenerationPipeline().process(requirement(text), options);
    }

    public static ProcessingContext generate(String text) {
        return generate(text, GenerationOptions.defaults());
    }

    public static String resource(String name) {
        try (var in = TestSupport.class.getResourceAsStream("/" + name)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
