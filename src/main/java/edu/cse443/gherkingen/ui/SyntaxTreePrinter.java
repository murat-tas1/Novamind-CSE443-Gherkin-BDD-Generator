package edu.cse443.gherkingen.ui;

import edu.cse443.gherkingen.domain.ActionNode;
import edu.cse443.gherkingen.domain.ActorNode;
import edu.cse443.gherkingen.domain.ConditionNode;
import edu.cse443.gherkingen.domain.ExpectedBehaviorNode;
import edu.cse443.gherkingen.domain.OutcomeNode;
import edu.cse443.gherkingen.domain.RequirementNode;
import edu.cse443.gherkingen.domain.SyntaxNode;
import edu.cse443.gherkingen.domain.SyntaxNodeVisitor;
import edu.cse443.gherkingen.domain.TriggerNode;
import java.util.List;

/** Visitor that draws a syntax tree as text. */
final class SyntaxTreePrinter implements SyntaxNodeVisitor {

    private final StringBuilder out = new StringBuilder();

    static String print(RequirementNode root) {
        SyntaxTreePrinter printer = new SyntaxTreePrinter();
        root.accept(printer);
        return printer.out.toString();
    }

    @Override
    public void visit(RequirementNode node) {
        out.append("RequirementNode \"").append(node.getTitle()).append("\"\n");
        List<SyntaxNode> children = node.children();
        for (int i = 0; i < children.size(); i++) {
            out.append(i == children.size() - 1 ? "└─ " : "├─ ");
            children.get(i).accept(this);
            out.append('\n');
        }
    }

    @Override
    public void visit(ActorNode node) {
        out.append("ActorNode").append(node.isSystem() ? " (system): " : ": ").append(node.getName());
    }

    @Override
    public void visit(ActionNode node) {
        out.append("ActionNode: ").append(node.getVerb());
        if (!node.getObject().isEmpty()) {
            out.append(" / ").append(node.getObject());
        }
    }

    @Override
    public void visit(ConditionNode node) {
        out.append("ConditionNode [").append(node.getKind()).append("]: ").append(node.getExpression());
    }

    @Override
    public void visit(TriggerNode node) {
        out.append("TriggerNode: ").append(node.getEvent());
    }

    @Override
    public void visit(ExpectedBehaviorNode node) {
        out.append("ExpectedBehaviorNode: ").append(node.getResponse());
    }

    @Override
    public void visit(OutcomeNode node) {
        out.append("OutcomeNode: ").append(node.getDescription());
    }
}
