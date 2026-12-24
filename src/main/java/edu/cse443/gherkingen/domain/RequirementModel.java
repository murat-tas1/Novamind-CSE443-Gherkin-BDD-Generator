package edu.cse443.gherkingen.domain;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Format-independent representation of a requirement (FR-13).
 *
 * <p>A FormatAdapter fills the model through its {@link Draft}. Elements that the requirement does not
 * state are {@code null} or empty; the validation rules decide whether that is an error.
 */
public final class RequirementModel {

    private final String sourceId;
    private final RequirementFormat sourceFormat;
    private final String sourceText;
    private final String featureDescription;
    private final List<SyntaxNode> elements;
    private final Map<ErrorCode, String> reasons;
    private final Map<ErrorCode, String> corrections;
    private final RequirementNode root;

    private RequirementModel(Draft draft, RequirementNode root) {
        this.sourceId = draft.requirement.getId();
        this.sourceFormat = draft.requirement.getFormat();
        this.sourceText = draft.requirement.getRawText();
        this.featureDescription = draft.featureDescription;
        this.elements = List.copyOf(draft.elements);
        this.reasons = Map.copyOf(draft.reasons);
        this.corrections = Map.copyOf(draft.corrections);
        this.root = root;
    }

    private RequirementModel(RequirementModel other, RequirementNode root) {
        this.sourceId = other.sourceId;
        this.sourceFormat = other.sourceFormat;
        this.sourceText = other.sourceText;
        this.featureDescription = other.featureDescription;
        this.elements = other.elements;
        this.reasons = other.reasons;
        this.corrections = other.corrections;
        this.root = Objects.requireNonNull(root);
    }

    /** Starts a model for {@code requirement}. */
    public static Draft draft(Requirement requirement) {
        return new Draft(requirement);
    }

    /** Returns a copy of this model that owns the syntax tree {@code newRoot}. */
    public RequirementModel withRoot(RequirementNode newRoot) {
        return new RequirementModel(this, newRoot);
    }

    /** Returns the identifier of the requirement. */
    public String sourceId() {
        return sourceId;
    }

    /** Returns the original format; for display only. */
    public RequirementFormat sourceFormat() {
        return sourceFormat;
    }

    /** Returns the requirement text. */
    public String sourceText() {
        return sourceText;
    }

    /** Returns the text placed below the feature name. */
    public String featureDescription() {
        return featureDescription;
    }

    /** Returns all nodes in the order in which the adapter added them. */
    public List<SyntaxNode> elements() {
        return elements;
    }

    /** Returns the main actor: the acting person if one is known, otherwise the system; may be {@code null}. */
    public ActorNode actor() {
        List<ActorNode> actors = nodes(ActorNode.class);
        return actors.stream().filter(a -> !a.isSystem()).findFirst()
                .orElse(actors.isEmpty() ? null : actors.get(0));
    }

    /** Returns the responding system, or {@code null} if the requirement does not name it. */
    public ActorNode system() {
        return nodes(ActorNode.class).stream().filter(ActorNode::isSystem).findFirst().orElse(null);
    }

    /** Returns the actions. */
    public List<ActionNode> actions() {
        return nodes(ActionNode.class);
    }

    /** Returns the trigger or {@code null}. */
    public TriggerNode trigger() {
        List<TriggerNode> triggers = nodes(TriggerNode.class);
        return triggers.isEmpty() ? null : triggers.get(0);
    }

    /** Returns the conditions of one kind. */
    public List<ConditionNode> conditions(ConditionKind kind) {
        return nodes(ConditionNode.class).stream().filter(c -> c.getKind() == kind)
                .collect(Collectors.toUnmodifiableList());
    }

    /** Returns the expected behaviors. */
    public List<ExpectedBehaviorNode> expectedBehaviors() {
        return nodes(ExpectedBehaviorNode.class);
    }

    /** Returns the outcome or {@code null}. */
    public OutcomeNode outcome() {
        List<OutcomeNode> outcomes = nodes(OutcomeNode.class);
        return outcomes.isEmpty() ? null : outcomes.get(0);
    }

    /** Returns the root of the syntax tree, or {@code null} before the tree is built. */
    public RequirementNode root() {
        return root;
    }

    /** Returns the format-specific explanation of a defect, or {@code fallback}. */
    public String reasonFor(ErrorCode code, String fallback) {
        return reasons.getOrDefault(code, fallback);
    }

    /** Returns the format-specific correction for a defect, or {@code fallback}. */
    public String correctionFor(ErrorCode code, String fallback) {
        return corrections.getOrDefault(code, fallback);
    }

    private <T extends SyntaxNode> List<T> nodes(Class<T> type) {
        return elements.stream().filter(type::isInstance).map(type::cast)
                .collect(Collectors.toUnmodifiableList());
    }

    /** Collects the elements of a model; node identifiers are assigned in order. */
    public static final class Draft {
        private final Requirement requirement;
        private final List<SyntaxNode> elements = new ArrayList<>();
        private final Map<ErrorCode, String> reasons = new EnumMap<>(ErrorCode.class);
        private final Map<ErrorCode, String> corrections = new EnumMap<>(ErrorCode.class);
        private String featureDescription = "";

        private Draft(Requirement requirement) {
            this.requirement = Objects.requireNonNull(requirement);
        }

        /** Returns the identifier for the next node. */
        public String nextId() {
            return "n" + (elements.size() + 1);
        }

        /** Adds a node. */
        public Draft add(SyntaxNode node) {
            elements.add(node);
            return this;
        }

        /** Sets the text placed below the feature name. */
        public Draft description(String text) {
            featureDescription = Objects.requireNonNull(text);
            return this;
        }

        /** Explains, in the terms of the source format, what a defect means and how to correct it. */
        public Draft hint(ErrorCode code, String reason, String correction) {
            reasons.put(code, reason);
            corrections.put(code, correction);
            return this;
        }

        /** Returns the finished model. */
        public RequirementModel build() {
            return new RequirementModel(this, null);
        }
    }
}
