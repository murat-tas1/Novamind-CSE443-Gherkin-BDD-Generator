package edu.cse443.gherkingen.domain;

import java.util.Objects;

/** What the actor does, split into a verb in its base form and the rest of the phrase. */
public final class ActionNode extends SyntaxNode {

    private final String verb;
    private final String object;

    /** Creates an action. */
    public ActionNode(String nodeId, TextSpan span, String verb, String object) {
        super(nodeId, span);
        this.verb = Objects.requireNonNull(verb);
        this.object = Objects.requireNonNull(object);
    }

    /** Returns the verb in its base form. */
    public String getVerb() {
        return verb;
    }

    /** Returns everything after the verb; may be empty. */
    public String getObject() {
        return object;
    }

    /** Returns verb and object as one phrase. */
    public String phrase() {
        return (verb + " " + object).trim();
    }

    @Override
    public void accept(SyntaxNodeVisitor visitor) {
        visitor.visit(this);
    }
}
