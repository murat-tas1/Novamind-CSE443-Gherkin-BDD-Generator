package edu.cse443.gherkingen.domain;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;

/** The user's choice of alternative-flow types (FR-51). Immutable. */
public final class GenerationOptions {

    private final Set<ScenarioType> enabledFlows;

    /** Creates options in which exactly {@code flows} and the normal flow are enabled. */
    public GenerationOptions(Set<ScenarioType> flows) {
        EnumSet<ScenarioType> copy = EnumSet.of(ScenarioType.NORMAL);
        copy.addAll(flows);
        this.enabledFlows = Collections.unmodifiableSet(copy);
    }

    /** Returns the defaults: every alternative flow except the exceptional one. */
    public static GenerationOptions defaults() {
        return new GenerationOptions(EnumSet.complementOf(EnumSet.of(ScenarioType.EXCEPTIONAL)));
    }

    /** Returns options with only the normal flow. */
    public static GenerationOptions normalOnly() {
        return new GenerationOptions(Set.of());
    }

    /** Returns options with every flow. */
    public static GenerationOptions all() {
        return new GenerationOptions(EnumSet.allOf(ScenarioType.class));
    }

    /** Returns whether scenarios of {@code type} are generated; the normal flow always is. */
    public boolean isEnabled(ScenarioType type) {
        return enabledFlows.contains(type);
    }

    /** Returns the enabled types. */
    public Set<ScenarioType> enabledFlows() {
        return enabledFlows;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof GenerationOptions && ((GenerationOptions) o).enabledFlows.equals(enabledFlows);
    }

    @Override
    public int hashCode() {
        return enabledFlows.hashCode();
    }
}
