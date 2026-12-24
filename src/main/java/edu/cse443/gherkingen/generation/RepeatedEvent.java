package edu.cse443.gherkingen.generation;

import edu.cse443.gherkingen.domain.EnglishGrammar;
import edu.cse443.gherkingen.domain.GherkinScenario;
import edu.cse443.gherkingen.domain.RequirementModel;
import edu.cse443.gherkingen.domain.ScenarioType;
import java.util.ArrayList;
import java.util.List;

/** Scenarios for an event that counts only after a number of repetitions ("three times"). */
final class RepeatedEvent {

    private RepeatedEvent() {
    }

    /** Builds the scenario in which the count reaches the limit and the one that stays just below it. */
    static List<GherkinScenario> scenarios(RequirementModel m, ScenarioBuilder b, StepPhraser p, NumericLimit limit) {
        List<GherkinScenario> result = new ArrayList<>();
        b.reset().type(ScenarioType.NORMAL)
                .title(p.responseTitle(m, false) + AbstractFlowStrategy.circumstance(m, p));
        AbstractFlowStrategy.givenContext(m, b, p);
        event(m, b, limit, limit.repetitions());
        AbstractFlowStrategy.thenExpected(m, b, p);
        result.add(b.build());

        b.reset().type(ScenarioType.BOUNDARY)
                .title(p.responseTitle(m, true) + " below the limit of " + limit.limitWithUnit());
        AbstractFlowStrategy.givenContext(m, b, p);
        event(m, b, limit, limit.repetitions() - 1);
        AbstractFlowStrategy.thenNotExpected(m, b, p);
        result.add(b.build());
        return result;
    }

    private static void event(RequirementModel m, ScenarioBuilder b, NumericLimit limit, int repetitions) {
        String once = limit.eventWithoutCount();
        if (repetitions > 1) {
            b.given(EnglishGrammar.perfect(once) + " " + limit.times(repetitions - 1), m.trigger());
        }
        b.when(repetitions == 0 ? EnglishGrammar.negate(once) : once, AbstractFlowStrategy.eventSources(m));
    }
}
