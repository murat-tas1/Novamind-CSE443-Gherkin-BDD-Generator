package edu.cse443.gherkingen.domain;

/** Visitor over the syntax tree; new operations are added without changing the node classes. */
public interface SyntaxNodeVisitor {
    /** Visits the root; the visitor decides whether to continue with the children. */
    void visit(RequirementNode node);

    /** Visits an actor. */
    void visit(ActorNode node);

    /** Visits an action. */
    void visit(ActionNode node);

    /** Visits a condition. */
    void visit(ConditionNode node);

    /** Visits a trigger. */
    void visit(TriggerNode node);

    /** Visits an expected behavior. */
    void visit(ExpectedBehaviorNode node);

    /** Visits an outcome. */
    void visit(OutcomeNode node);
}
