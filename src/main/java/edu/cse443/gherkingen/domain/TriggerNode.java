package edu.cse443.gherkingen.domain;

import java.util.Objects;

/** The event that starts the behavior. */
public final class TriggerNode extends SyntaxNode {

    private final String event;

    /** Creates a trigger. */
    public TriggerNode(String nodeId, TextSpan span, String event) {
        super(nodeId, span);
        this.event = Objects.requireNonNull(event);
    }

    /** Returns the event as a clause, for example "the user clicks Save". */
    public String getEvent() {
        return event;
    }

    @Override
    public void accept(SyntaxNodeVisitor visitor) {
        visitor.visit(this);
    }
}
