package edu.cse443.gherkingen.domain;

import java.util.Objects;

/** The benefit that is reached when the behavior succeeds. */
public final class OutcomeNode extends SyntaxNode {

    private final String description;

    /** Creates an outcome. */
    public OutcomeNode(String nodeId, TextSpan span, String description) {
        super(nodeId, span);
        this.description = Objects.requireNonNull(description);
    }

    /** Returns the outcome as a clause in the third person. */
    public String getDescription() {
        return description;
    }

    @Override
    public void accept(SyntaxNodeVisitor visitor) {
        visitor.visit(this);
    }
}
