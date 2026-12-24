package edu.cse443.gherkingen.parsing;

import edu.cse443.gherkingen.domain.ActionNode;
import edu.cse443.gherkingen.domain.EnglishGrammar;
import edu.cse443.gherkingen.domain.RequirementModel;
import edu.cse443.gherkingen.domain.RequirementNode;
import edu.cse443.gherkingen.domain.TextSpan;

/** Builds the requirement syntax tree from the elements of a model (FR-14). */
public final class SyntaxTreeFactory {

    /** Returns the root of the syntax tree of {@code model}. */
    public RequirementNode build(RequirementModel model) {
        ActionNode action = model.actions().get(0);
        return new RequirementNode("n0", new TextSpan(0, model.sourceText().length()),
                EnglishGrammar.capitalize(action.phrase()), model.elements());
    }
}
