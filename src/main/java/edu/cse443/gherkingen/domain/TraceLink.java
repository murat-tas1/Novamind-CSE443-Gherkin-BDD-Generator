package edu.cse443.gherkingen.domain;

/**
 * Link from a step to a syntax node from which the step was derived (FR-41).
 *
 * @param nodeId identifier of the node
 * @param nodeType type of the node, for example {@code ConditionNode [STATE]}
 * @param span position of the node in the requirement text
 */
public record TraceLink(String nodeId, String nodeType, TextSpan span) {

    /** Creates the link to {@code node}. */
    public static TraceLink to(SyntaxNode node) {
        String type = node.typeName();
        if (node instanceof ConditionNode) {
            type += " [" + ((ConditionNode) node).getKind() + "]";
        } else if (node instanceof ActorNode && ((ActorNode) node).isSystem()) {
            type += " [SYSTEM]";
        }
        return new TraceLink(node.getNodeId(), type, node.getSpan());
    }
}
