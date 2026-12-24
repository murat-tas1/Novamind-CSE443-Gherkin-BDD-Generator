package edu.cse443.gherkingen.ui;

import edu.cse443.gherkingen.app.ExampleCatalog;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.VBox;
import javafx.stage.Window;

/** Explains the supported requirement patterns with one example each. */
final class HelpDialog extends Dialog<Void> {

    HelpDialog(Window owner) {
        initOwner(owner);
        setTitle("Help");
        VBox content = new VBox(8, Ui.heading("How to use"),
                Ui.hint("1. Type a requirement or choose Insert example.\n2. Press Generate scenarios (Ctrl+Enter).\n"
                        + "3. Copy the Gherkin text or export it as a .feature file.\n"
                        + "To process many requirements, import a UTF-8 text file with a blank line between them."),
                Ui.heading("Supported patterns"));
        for (ExampleCatalog.Example example : ExampleCatalog.examples()) {
            Label name = new Label(example.name());
            name.getStyleClass().add("key");
            Label text = new Label(example.text());
            text.setWrapText(true);
            text.setMinHeight(USE_PREF);
            content.getChildren().add(new VBox(2, name, text));
        }
        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.setPrefSize(580, 460);
        scroll.getStyleClass().add("plain-scroll");
        getDialogPane().setContent(scroll);
        getDialogPane().getStylesheets().add(getClass().getResource("/styles.css").toExternalForm());
        getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
    }

    private static final double USE_PREF = javafx.scene.layout.Region.USE_PREF_SIZE;
}
