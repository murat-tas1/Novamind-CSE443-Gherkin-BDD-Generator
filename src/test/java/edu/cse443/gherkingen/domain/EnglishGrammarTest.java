package edu.cse443.gherkingen.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class EnglishGrammarTest {

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "the user enters a password | the user does not enter a password",
        "the user does not enter a password | the user enters a password",
        "the payment is declined | the payment is not declined",
        "the payment is not declined | the payment is declined",
        "the user has an account | the user does not have an account",
        "the session has expired | the session has not expired",
        "the user cannot log in | the user can log in",
        "the user can log in | the user cannot log in",
        "login requests fail | login requests do not fail",
        "the number of login requests exceeds 100 | the number of login requests does not exceed 100",
        "the file that is uploaded exceeds 10 MB | the file that is uploaded does not exceed 10 MB",
        "more than 3 requests arrive | no more than 3 requests arrive",
        "at least 3 requests arrive | fewer than 3 requests arrive",
        "rain | it is not the case that rain"})
    void negates_clauses(String clause, String expected) {
        assertEquals(expected, EnglishGrammar.negate(clause));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "the user can access the dashboard | the user should be able to access the dashboard",
        "the user cannot lose data | the user should not be able to lose data",
        "the account is secure | the account should be secure",
        "the user does not miss it | the user should not miss it",
        "the user has a backup | the user should have a backup",
        "the team will win | the team should win",
        "the user finds the course | the user should find the course"})
    void turns_clauses_into_expectations(String clause, String expected) {
        assertEquals(expected, EnglishGrammar.expectation(clause));
    }

    @Test
    void has_no_expectation_without_a_verb() {
        assertNull(EnglishGrammar.expectation("better overview"));
    }

    @ParameterizedTest
    @CsvSource({"enter,enters,entered,entering", "submit,submits,submitted,submitting", "send,sends,sent,sending",
        "store,stores,stored,storing", "copy,copies,copied,copying", "play,plays,played,playing",
        "publish,publishes,published,publishing", "be,is,been,being", "have,has,had,having", "log,logs,logged,logging",
        "run,runs,run,running", "go,goes,gone,going"})
    void inflects_verbs(String base, String third, String participle, String gerund) {
        assertEquals(third, EnglishGrammar.thirdPerson(base));
        assertEquals(participle, EnglishGrammar.participle(base));
        assertEquals(gerund, EnglishGrammar.gerund(base));
        assertEquals(base, EnglishGrammar.baseOfThirdPerson(third));
    }

    @Test
    void builds_the_present_perfect() {
        assertEquals("the user has entered a PIN", EnglishGrammar.perfect("the user enters a PIN"));
        assertEquals("the door has been open", EnglishGrammar.perfect("the door is open"));
        assertEquals("login attempts have failed", EnglishGrammar.perfect("login attempts fail"));
        assertEquals("rain", EnglishGrammar.perfect("rain"));
        assertEquals("the user can enter", EnglishGrammar.perfect("the user can enter"));
    }

    @Test
    void recognizes_word_classes() {
        assertTrue(EnglishGrammar.isPerson("the registered user"));
        assertTrue(EnglishGrammar.isPerson("team members"));
        assertFalse(EnglishGrammar.isPerson("the user session"));
        assertTrue(EnglishGrammar.isPlural("accounts"));
        assertFalse(EnglishGrammar.isPlural("access"));
        assertEquals("the user", EnglishGrammar.subjectOf("the user clicks Save"));
        assertEquals("", EnglishGrammar.subjectOf("rain"));
    }

    @Test
    void handles_articles_and_case() {
        assertEquals("an invalid file", EnglishGrammar.withIndefiniteArticle("invalid file"));
        assertEquals("a user", EnglishGrammar.withIndefiniteArticle("user"));
        assertEquals("file", EnglishGrammar.withoutArticle("the file"));
        assertEquals("ATM", EnglishGrammar.decapitalize("ATM"));
        assertEquals("the file", EnglishGrammar.decapitalize("The file"));
    }
}
