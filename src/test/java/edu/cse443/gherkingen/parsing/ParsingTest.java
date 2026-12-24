package edu.cse443.gherkingen.parsing;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.cse443.gherkingen.TestSupport;
import edu.cse443.gherkingen.domain.ClauseKind;
import edu.cse443.gherkingen.domain.ConditionKind;
import edu.cse443.gherkingen.domain.EarsPattern;
import edu.cse443.gherkingen.domain.RequirementFormat;
import edu.cse443.gherkingen.domain.RequirementModel;
import edu.cse443.gherkingen.domain.SyntaxNode;
import edu.cse443.gherkingen.domain.UserStory;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ParsingTest {

    private final Tokenizer tokenizer = new Tokenizer();

    @Test
    void tokens_have_kinds_and_positions() {
        List<Token> tokens = tokenizer.tokenize("When \"Save, now\" costs 2.50, stop.");
        assertEquals(List.of("When", "\"Save, now\"", "costs", "2.50", ",", "stop", "."),
                tokens.stream().map(Token::text).collect(Collectors.toList()));
        assertEquals(TokenKind.KEYWORD, tokens.get(0).kind());
        assertEquals(TokenKind.NUMBER, tokens.get(3).kind());
        assertEquals(TokenKind.SYMBOL, tokens.get(4).kind());
        assertEquals(5, tokens.get(1).start());
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "The system shall stop. | UBIQUITOUS",
        "When x happens, the system shall stop. | EVENT_DRIVEN",
        "While x lasts, the system shall stop. | STATE_DRIVEN",
        "If x fails, then the system shall stop. | UNWANTED_BEHAVIOR",
        "Where x is included, the system shall stop. | OPTIONAL_FEATURE",
        "While x lasts, when y happens, the system shall stop. | COMPLEX"})
    void identifies_ears_patterns(String text, EarsPattern expected) {
        assertEquals(expected, new EarsPatternMatcher().match(tokenizer.tokenize(text)));
    }

    @Test
    void separates_clauses() {
        var clauses = new EarsPatternMatcher().clauses(
                tokenizer.tokenize("If red, green or blue is missing, then the system shall stop."));
        assertEquals(7, clauses.get(ClauseKind.IF).size());
        assertEquals("stop", clauses.get(ClauseKind.RESPONSE).get(0).text());
    }

    @Test
    void detects_formats_from_keywords() {
        FormatRegistry registry = TestSupport.registry();
        assertEquals(Optional.of(RequirementFormat.USER_STORY), registry.detect(TestSupport.LOGIN_STORY));
        assertEquals(Optional.of(RequirementFormat.EARS), registry.detect(TestSupport.LOCKOUT));
        assertEquals(Optional.empty(), registry.detect("Login should be fast."));
        assertEquals(Set.of(RequirementFormat.EARS, RequirementFormat.USER_STORY), registry.supportedFormats());
        assertThrows(IllegalArgumentException.class,
                () -> registry.handlerFor(new RequirementFormat("X", "X", "")));
    }

    @Test
    void user_story_parts_and_variants() {
        UserStoryFormatHandler handler = new UserStoryFormatHandler();
        for (String text : List.of("As an online shopper, I want to pay, so that I get my order.",
                "as an online shopper I would like to pay so that I get my order",
                "As an online shopper, I'd like to pay,\n so that I get my order!")) {
            assertEquals(List.of(), handler.checkSyntax(text));
            UserStory story = (UserStory) handler.parse(TestSupport.requirement(text), List.of());
            assertEquals("online shopper", story.getRole());
            assertEquals("to pay", story.getCapability());
            assertEquals("I get my order", story.getBenefit());
        }
        assertFalse(handler.checkSyntax("I want to pay").isEmpty());
    }

    @Test
    void ears_adapter_extracts_all_elements() {
        RequirementModel m = TestSupport.generate("While the pump is running, where a sensor is installed, when the "
                + "operator presses Stop, the controller shall stop the pump and log the event within 2 seconds.")
                .getModel();
        assertEquals("operator", m.actor().getName());
        assertEquals("controller", m.system().getName());
        assertEquals("the pump is running", m.conditions(ConditionKind.STATE).get(0).getExpression());
        assertEquals("a sensor is installed", m.conditions(ConditionKind.FEATURE_OPTION).get(0).getExpression());
        assertEquals("the operator presses Stop", m.trigger().getEvent());
        assertEquals(2, m.expectedBehaviors().size());
        assertEquals("log the event", m.expectedBehaviors().get(1).getResponse());
        assertEquals("within 2 seconds", m.conditions(ConditionKind.CONSTRAINT).get(0).getExpression());
        assertNull(m.outcome());
        for (SyntaxNode node : m.root().children()) {
            assertFalse(node.getSpan().in(m.sourceText()).isBlank());
        }
    }

    @Test
    void user_story_adapter_uses_the_third_person() {
        RequirementModel m = TestSupport.generate("As a driver, I want the system to notify me about traffic, so that "
                + "I don't waste my time.").getModel();
        assertEquals("let", m.actions().get(0).getVerb());
        assertEquals("the system notify the user about traffic", m.actions().get(0).getObject());
        assertEquals("the user does not waste the time", m.outcome().getDescription());
        assertEquals("the user can work", UserStoryAdapter.thirdPerson("to work"));
        assertEquals("the user always knows the state", UserStoryAdapter.thirdPerson("I always know the state"));
    }

    @Test
    void coordinated_objects_are_not_split_into_responses() {
        assertEquals(1, TestSupport.generate("The system shall display the name and address of the customer.")
                .getModel().expectedBehaviors().size());
        assertTrue(TestSupport.generate("The system shall save the file, close the window and exit.")
                .getModel().expectedBehaviors().size() == 3);
    }
}
