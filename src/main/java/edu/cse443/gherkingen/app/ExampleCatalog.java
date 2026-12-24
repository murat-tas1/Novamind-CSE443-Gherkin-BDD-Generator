package edu.cse443.gherkingen.app;

import java.util.List;

/** Built-in example requirements, one for each EARS pattern and one user story (NFR-4). */
public final class ExampleCatalog {

    /**
     * An example.
     *
     * @param name name of the pattern
     * @param text the requirement
     */
    public record Example(String name, String text) {
        @Override
        public String toString() {
            return name;
        }
    }

    private static final List<Example> EXAMPLES = List.of(
            new Example("User story", "As a registered user, I want to log in with my e-mail and password, so that I "
                    + "can access my dashboard."),
            new Example("EARS – ubiquitous", "The system shall encrypt all stored passwords."),
            new Example("EARS – event-driven", "When the customer submits the order form, the shop shall display an "
                    + "order confirmation within 2 seconds."),
            new Example("EARS – state-driven", "While the user is logged in, the system shall refresh the session "
                    + "token every 5 minutes."),
            new Example("EARS – unwanted behavior", "If the user enters an invalid password three times, then the "
                    + "authentication service shall lock the user account for 15 minutes."),
            new Example("EARS – optional feature", "Where two-factor authentication is enabled, the system shall "
                    + "request a verification code."),
            new Example("EARS – complex", "While the user is logged in, when the user submits the payment form, if "
                    + "the card is declined, then the shop shall display an error message and keep the shopping cart."));

    private ExampleCatalog() {
    }

    /** Returns the examples. */
    public static List<Example> examples() {
        return EXAMPLES;
    }
}
