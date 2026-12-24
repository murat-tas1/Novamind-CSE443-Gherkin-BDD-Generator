package edu.cse443.gherkingen.domain;

import java.util.Objects;

/** A response that the system shall show. */
public final class ExpectedBehaviorNode extends SyntaxNode {

    private final String response;

    /** Creates an expected behavior. */
    public ExpectedBehaviorNode(String nodeId, TextSpan span, String response) {
        super(nodeId, span);
        this.response = Objects.requireNonNull(response);
    }

    /** Returns the response, starting with a verb in its base form or with "not". */
    public String getResponse() {
        return response;
    }

    @Override
    public void accept(SyntaxNodeVisitor visitor) {
        visitor.visit(this);
    }
}
