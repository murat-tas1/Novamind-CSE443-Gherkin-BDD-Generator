package edu.cse443.gherkingen.domain;

/** The English Gherkin step keywords. */
public enum StepKeyword {
    /** Context. */
    GIVEN("Given"),
    /** Event or action. */
    WHEN("When"),
    /** Expected result. */
    THEN("Then"),
    /** Continues the previous step type. */
    AND("And"),
    /** Continues the previous step type with a contrast. */
    BUT("But");

    private final String text;

    StepKeyword(String text) {
        this.text = text;
    }

    /** Returns the keyword as written in a feature file. */
    public String text() {
        return text;
    }
}
