package edu.cse443.gherkingen.domain;

import java.util.Objects;

/** A condition, state, optional feature or constraint. */
public final class ConditionNode extends SyntaxNode {

    private final String expression;
    private final ConditionKind kind;

    /** Creates a condition. */
    public ConditionNode(String nodeId, TextSpan span, String expression, ConditionKind kind) {
        super(nodeId, span);
        this.expression = Objects.requireNonNull(expression);
        this.kind = Objects.requireNonNull(kind);
    }

    /** Returns the condition as text. */
    public String getExpression() {
        return expression;
    }

    /** Returns the kind of the condition. */
    public ConditionKind getKind() {
        return kind;
    }

    @Override
    public void accept(SyntaxNodeVisitor visitor) {
        visitor.visit(this);
    }
}
