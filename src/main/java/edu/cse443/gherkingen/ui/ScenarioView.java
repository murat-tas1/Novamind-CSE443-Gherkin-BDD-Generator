package edu.cse443.gherkingen.ui;

import edu.cse443.gherkingen.domain.GherkinFeature;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;

/** Shows generated Gherkin with highlighted keywords (UC-5, NFR-3). */
final class ScenarioView extends VBox {

    private static final Pattern KEYWORD =
            Pattern.compile("^(\\s*)(Feature:|Scenario:|(?:Given|When|Then|And|But)(?= ))(.*)$");

    private final TextFlow text = new TextFlow();
    private final Label count = Ui.hint("");
    private final Button copy;
    private final Button export;
    private String gherkinText = "";

    ScenarioView(Runnable onExport, Runnable onCopied) {
        super(8);
        text.setId("gherkin");
        ScrollPane scroll = new ScrollPane(text);
        scroll.setFitToWidth(true);
        scroll.getStyleClass().add("code-pane");
        VBox.setVgrow(scroll, Priority.ALWAYS);
        copy = Ui.button("copy", "Copy to clipboard", () -> {
            ClipboardContent content = new ClipboardContent();
            content.putString(gherkinText);
            Clipboard.getSystemClipboard().setContent(content);
            onCopied.run();
        });
        export = Ui.primary("export", "Export .feature…", onExport);
        getChildren().addAll(scroll, Ui.row(copy, export, count));
        clear();
    }

    void show(String gherkin, GherkinFeature feature) {
        gherkinText = gherkin;
        text.getChildren().clear();
        for (String line : gherkin.split("\n", -1)) {
            Matcher m = KEYWORD.matcher(line);
            if (m.matches()) {
                add(m.group(1), "code-text");
                add(m.group(2), m.group(2).endsWith(":") ? "code-section" : "code-keyword");
                add(m.group(3) + "\n", "code-text");
            } else {
                add(line + "\n", "code-comment");
            }
        }
        int n = feature.scenarios().size();
        count.setText(n + (n == 1 ? " scenario" : " scenarios") + " · 1 feature");
        copy.setDisable(false);
        export.setDisable(false);
    }

    void clear() {
        showMessage("No scenarios yet.\nEnter a requirement and press Generate scenarios.");
    }

    void showMessage(String message) {
        gherkinText = "";
        text.getChildren().clear();
        add(message, "code-comment");
        count.setText("");
        copy.setDisable(true);
        export.setDisable(true);
    }

    private void add(String content, String styleClass) {
        Text node = new Text(content);
        node.getStyleClass().addAll("code", styleClass);
        text.getChildren().add(node);
    }
}
