package edu.cse443.gherkingen.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.cse443.gherkingen.TestSupport;
import edu.cse443.gherkingen.app.ApplicationContext;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Path;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.image.WritableImage;
import javafx.scene.input.Clipboard;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;
import javafx.stage.Stage;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Operates the real window. The test is skipped on machines without a display. With
 * {@code -Dscreenshots=folder} it also saves pictures of the screens.
 */
class UserInterfaceTest {

    @TempDir
    Path home;

    private ApplicationContext context;
    private Stage stage;
    private MainController controller;

    @BeforeAll
    static void startToolkit() throws InterruptedException {
        boolean linuxWithoutDisplay = System.getProperty("os.name").startsWith("Linux")
                && System.getenv("DISPLAY") == null;
        Assumptions.assumeFalse(linuxWithoutDisplay, "no display");
        CountDownLatch started = new CountDownLatch(1);
        Platform.startup(started::countDown);
        assertTrue(started.await(20, TimeUnit.SECONDS));
        Platform.setImplicitExit(false);
    }

    @BeforeEach
    void open() throws Exception {
        context = new ApplicationContext(home.resolve("app"));
        context.start();
        onFx(() -> {
            stage = new Stage();
            controller = new MainController(stage, context.generationService(), context.historyService(),
                    context.optionsService(), context.backgroundRunner());
            Scene scene = new Scene(controller.getView(), 1180, 760);
            scene.getStylesheets().add(getClass().getResource("/styles.css").toExternalForm());
            stage.setScene(scene);
            stage.show();
            controller.showStartup("");
            return null;
        });
    }

    @AfterEach
    void close() throws Exception {
        if (stage != null) {
            onFx(() -> {
                assertTrue(controller.confirmClose());
                stage.close();
                return null;
            });
            context.shutdown();
        }
    }

    private static <T> T onFx(Callable<T> work) throws Exception {
        FutureTask<T> task = new FutureTask<>(work);
        Platform.runLater(task);
        return task.get(20, TimeUnit.SECONDS);
    }

    @SuppressWarnings("unchecked")
    private <T extends Node> T find(String id) {
        return (T) stage.getScene().getRoot().lookup("#" + id);
    }

    private void click(String id) throws Exception {
        onFx(() -> {
            Button button = find(id);
            assertFalse(button.isDisabled(), id);
            button.fire();
            return null;
        });
        awaitIdle();
    }

    /** Waits until the background thread and then the FX thread have nothing left to do. */
    private void awaitIdle() throws Exception {
        for (int i = 0; i < 3; i++) {
            CountDownLatch done = new CountDownLatch(1);
            context.backgroundRunner().run(() -> {
                done.countDown();
                return null;
            });
            assertTrue(done.await(20, TimeUnit.SECONDS));
            onFx(() -> null);
        }
    }

    private String status() throws Exception {
        return onFx(() -> ((Label) find("status")).getText());
    }

    private void enter(String text) throws Exception {
        onFx(() -> {
            ((TextArea) find("requirementText")).setText(text);
            return null;
        });
    }

    private String gherkin() throws Exception {
        return onFx(() -> ((TextFlow) find("gherkin")).getChildren().stream().map(n -> ((Text) n).getText())
                .collect(Collectors.joining()));
    }

    private void screenshot(String name) throws Exception {
        String folder = System.getProperty("screenshots");
        if (folder == null) {
            return;
        }
        Thread.sleep(300);
        WritableImage image = onFx(() -> stage.getScene().snapshot(null));
        int w = (int) image.getWidth();
        int h = (int) image.getHeight();
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                out.setRGB(x, y, image.getPixelReader().getArgb(x, y));
            }
        }
        ImageIO.write(out, "png", new File(folder, name + ".png"));
    }

    @Test
    void generates_copies_and_shows_the_trace() throws Exception {
        assertEquals(TestSupport.LOGIN_STORY, onFx(() -> ((TextArea) find("requirementText")).getText()));
        enter(TestSupport.LOCKOUT);
        click("generate");
        assertTrue(gherkin().startsWith(TestSupport.resource("golden/lockout.feature")));
        assertTrue(status().contains("Scenario Construction ✓"), status());
        screenshot("editor");

        click("copy");
        assertEquals(TestSupport.resource("golden/lockout.feature"),
                onFx(() -> Clipboard.getSystemClipboard().getString()));

        onFx(() -> {
            ((TabPane) find("tabs")).getSelectionModel().select(1);
            return null;
        });
        String marked = onFx(() -> {
            stage.getScene().getRoot().applyCss();
            stage.getScene().getRoot().layout();
            ((TableView<?>) find("traceTable")).getSelectionModel().select(4);
            return ((TextFlow) find("traceSource")).getChildren().stream()
                    .filter(n -> n.getStyleClass().contains("source-marked")).map(n -> ((Text) n).getText())
                    .collect(Collectors.joining());
        });
        assertEquals("for 15 minutes", marked);
        assertTrue(onFx(() -> ((TextArea) find("syntaxTree")).getText()).contains("ActionNode: lock / the user account"));
        screenshot("traceability");
    }

    @Test
    void reports_an_error_and_keeps_the_text() throws Exception {
        String text = "When the user clicks Save, the system shall.";
        enter(text);
        click("validate");
        assertTrue(onFx(() -> find("errorReport").isVisible()));
        assertEquals(text, onFx(() -> ((TextArea) find("requirementText")).getText()));
        assertTrue(status().endsWith("Structural Validation ✗"), status());
        assertTrue(onFx(() -> find("export").isDisabled()));
        screenshot("error");
        click("editRequirement");
        assertFalse(onFx(() -> find("errorReport").isVisible()));

        enter("");
        click("generate");
        assertTrue(onFx(() -> find("errorReport").isVisible()));
    }

    @Test
    void validates_without_generating() throws Exception {
        click("validate");
        assertTrue(gherkin().startsWith("The requirement is valid."));
        assertTrue(status().startsWith("Valid"));
    }

    @Test
    void imports_a_collection_and_uses_the_history() throws Exception {
        onFx(() -> {
            controller.importFile(Path.of("samples/login-requirements.txt"));
            return null;
        });
        awaitIdle();
        String numbers = onFx(() -> ((Label) find("collectionNumbers")).getText());
        assertTrue(numbers.startsWith("12 requirements · 10 generated · 2 failed"), numbers);
        screenshot("collection");
        click("openSelected");
        assertTrue(gherkin().startsWith("Feature: Log in with e-mail and password"));

        click("history");
        assertEquals(10, onFx(() -> ((TableView<?>) find("historyTable")).getItems().size()));
        screenshot("history");
        onFx(() -> {
            ((TextField) find("historyQuery")).setText("lock");
            return null;
        });
        awaitIdle();
        assertEquals(1, onFx(() -> {
            TableView<?> table = find("historyTable");
            table.getSelectionModel().selectFirst();
            return table.getItems().size();
        }));
        click("reload");
        assertTrue(gherkin().startsWith("Feature: Lock the user account"));
        assertEquals("EARS", onFx(() -> String.valueOf(((ComboBox<?>) find("formatChoice")).getValue())));
    }

    @Test
    void alternative_flows_can_be_disabled() throws Exception {
        onFx(() -> {
            ((CheckBox) find("flowINVALID_INPUT")).fire();
            ((CheckBox) find("flowMISSING_INFORMATION")).fire();
            return null;
        });
        click("generate");
        assertEquals(1, gherkin().split("Scenario:").length - 1);
    }
}
