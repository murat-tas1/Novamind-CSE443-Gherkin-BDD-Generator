package edu.cse443.gherkingen.domain;

import java.util.Objects;

/** The person, role or system that performs or initiates the behavior. */
public final class ActorNode extends SyntaxNode {

    private final String name;
    private final boolean system;

    /**
     * Creates an actor.
     *
     * @param name name without article
     * @param system whether the actor is the system that responds, not a person
     */
    public ActorNode(String nodeId, TextSpan span, String name, boolean system) {
        super(nodeId, span);
        this.name = Objects.requireNonNull(name);
        this.system = system;
    }

    /** Returns the name without article. */
    public String getName() {
        return name;
    }

    /** Returns whether the actor is the responding system. */
    public boolean isSystem() {
        return system;
    }

    @Override
    public void accept(SyntaxNodeVisitor visitor) {
        visitor.visit(this);
    }
}
