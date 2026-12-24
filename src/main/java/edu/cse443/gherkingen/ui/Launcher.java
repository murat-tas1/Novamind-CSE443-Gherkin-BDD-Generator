package edu.cse443.gherkingen.ui;

/**
 * Entry point of the executable JAR. It does not extend {@code Application}, because Java refuses to start
 * such a class from the class path when JavaFX is bundled in the JAR.
 */
public final class Launcher {

    private Launcher() {
    }

    /** Starts the application. */
    public static void main(String[] args) {
        GherkinGeneratorApp.launchApp(args);
    }
}
