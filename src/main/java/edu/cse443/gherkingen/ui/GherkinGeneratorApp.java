package edu.cse443.gherkingen.ui;

import edu.cse443.gherkingen.app.ApplicationContext;
import java.util.logging.Level;
import java.util.logging.Logger;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;
import javafx.stage.Stage;

/** The JavaFX application: starts the context, shows the main window and shuts everything down. */
public final class GherkinGeneratorApp extends Application {

    private static final Logger LOG = Logger.getLogger(GherkinGeneratorApp.class.getName());

    private final ApplicationContext context = new ApplicationContext();

    static void launchApp(String[] args) {
        launch(args);
    }

    @Override
    public void init() {
        context.start();
    }

    @Override
    public void start(Stage stage) {
        MainController controller = new MainController(stage, context.generationService(), context.historyService(),
                context.optionsService(), context.backgroundRunner());
        Thread.setDefaultUncaughtExceptionHandler((thread, error) -> {
            LOG.log(Level.SEVERE, "Uncaught exception in " + thread.getName(), error);
            controller.showUnexpectedFault();
        });
        double width = context.optionsService().getSettings().windowWidth();
        double height = context.optionsService().getSettings().windowHeight();
        Scene scene = new Scene(controller.getView(), width, height);
        scene.getStylesheets().add(getClass().getResource("/styles.css").toExternalForm());
        scene.getAccelerators().put(new KeyCodeCombination(KeyCode.ENTER, KeyCombination.SHORTCUT_DOWN),
                controller::onGenerate);
        scene.getAccelerators().put(new KeyCodeCombination(KeyCode.O, KeyCombination.SHORTCUT_DOWN),
                controller::onImport);
        stage.setTitle("Gherkin & BDD Scenario Generator");
        stage.setMinWidth(860);
        stage.setMinHeight(600);
        stage.setScene(scene);
        stage.setOnCloseRequest(event -> {
            if (!controller.confirmClose()) {
                event.consume();
            }
        });
        stage.show();
        controller.showStartup(context.startupNotice());
    }

    @Override
    public void stop() {
        context.shutdown();
    }
}
