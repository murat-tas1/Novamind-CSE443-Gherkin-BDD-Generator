package edu.cse443.gherkingen.domain;

import java.util.List;
import java.util.Objects;

/** Root of the syntax tree; composed of the other nodes. */
public final class RequirementNode extends SyntaxNode {

    private final String title;
    private final List<SyntaxNode> children;

    /** Creates the root. */
    public RequirementNode(String nodeId, TextSpan span, String title, List<SyntaxNode> children) {
        super(nodeId, span);
        this.title = Objects.requireNonNull(title);
        this.children = List.copyOf(children);
    }

    /** Returns the short title of the requirement. */
    public String getTitle() {
        return title;
    }

    /** Returns the child nodes in a fixed order. */
    public List<SyntaxNode> children() {
        return children;
    }

    @Override
    public void accept(SyntaxNodeVisitor visitor) {
        visitor.visit(this);
    }
}
