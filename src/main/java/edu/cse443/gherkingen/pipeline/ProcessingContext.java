package edu.cse443.gherkingen.pipeline;

import edu.cse443.gherkingen.domain.GenerationOptions;
import edu.cse443.gherkingen.domain.GherkinFeature;
import edu.cse443.gherkingen.domain.ProcessingError;
import edu.cse443.gherkingen.domain.Requirement;
import edu.cse443.gherkingen.domain.RequirementFormat;
import edu.cse443.gherkingen.domain.RequirementModel;
import edu.cse443.gherkingen.parsing.Token;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/** Carries one requirement and all intermediate results through the chain. */
public final class ProcessingContext {

    private final GenerationOptions options;
    private final List<ProcessingError> errors = new ArrayList<>();
    private final List<String> completedStages = new ArrayList<>();
    private Requirement requirement;
    private RequirementFormat format;
    private List<Token> tokens = List.of();
    private RequirementModel model;
    private GherkinFeature feature;

    /** Creates the context of one request. */
    public ProcessingContext(Requirement requirement, GenerationOptions options) {
        this.requirement = Objects.requireNonNull(requirement);
        this.options = Objects.requireNonNull(options);
    }

    /** Returns the requirement; after structural validation this is the format-specific object. */
    public Requirement getRequirement() {
        return requirement;
    }

    /** Replaces the requirement by its parsed form. */
    public void setRequirement(Requirement requirement) {
        this.requirement = Objects.requireNonNull(requirement);
    }

    /** Returns the generation options. */
    public GenerationOptions getOptions() {
        return options;
    }

    /** Returns the format, or {@code null} if it is not determined. */
    public RequirementFormat getFormat() {
        return format;
    }

    /** Sets the format. */
    public void setFormat(RequirementFormat format) {
        this.format = format;
    }

    /** Returns the tokens. */
    public List<Token> getTokens() {
        return tokens;
    }

    /** Sets the tokens. */
    public void setTokens(List<Token> tokens) {
        this.tokens = List.copyOf(tokens);
    }

    /** Returns the model or {@code null}. */
    public RequirementModel getModel() {
        return model;
    }

    /** Sets the model. */
    public void setModel(RequirementModel model) {
        this.model = model;
    }

    /** Returns the feature or {@code null}. */
    public GherkinFeature getFeature() {
        return feature;
    }

    /** Sets the feature. */
    public void setFeature(GherkinFeature feature) {
        this.feature = feature;
    }

    /** Adds an error or warning. */
    public void addError(ProcessingError error) {
        errors.add(error);
    }

    /** Returns all errors and warnings. */
    public List<ProcessingError> getErrors() {
        return Collections.unmodifiableList(errors);
    }

    /** Returns whether an error, not only a warning, was reported. */
    public boolean hasErrors() {
        return errors.stream().anyMatch(e -> !e.isWarning());
    }

    /** Records that a stage has finished successfully. */
    void stageCompleted(String stageName) {
        completedStages.add(stageName);
    }

    /** Returns the names of the successful stages in order. */
    public List<String> getCompletedStages() {
        return Collections.unmodifiableList(completedStages);
    }
}
