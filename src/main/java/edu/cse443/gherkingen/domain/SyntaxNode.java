package edu.cse443.gherkingen.domain;

import java.util.Objects;

/** A typed logical element of a requirement. Nodes are immutable. */
public abstract class SyntaxNode {

    private final String nodeId;
    private final TextSpan span;

    /** Creates a node that was extracted from {@code span}. */
    protected SyntaxNode(String nodeId, TextSpan span) {
        this.nodeId = Objects.requireNonNull(nodeId);
        this.span = Objects.requireNonNull(span);
    }

    /** Returns the identifier, unique inside one requirement. */
    public String getNodeId() {
        return nodeId;
    }

    /** Returns the text span from which the node was extracted (FR-15). */
    public TextSpan getSpan() {
        return span;
    }

    /** Returns the name of the node type, for example {@code ActorNode}. */
    public String typeName() {
        return getClass().getSimpleName();
    }

    /** Calls the method of {@code visitor} that belongs to this node type. */
    public abstract void accept(SyntaxNodeVisitor visitor);
}
