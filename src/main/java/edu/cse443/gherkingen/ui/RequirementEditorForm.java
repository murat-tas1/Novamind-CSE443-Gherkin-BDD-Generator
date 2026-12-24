package edu.cse443.gherkingen.ui;

import edu.cse443.gherkingen.app.ExampleCatalog;
import edu.cse443.gherkingen.domain.FormatChoice;
import edu.cse443.gherkingen.domain.GenerationOptions;
import java.util.List;
import java.util.function.Consumer;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.MenuButton;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TextArea;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/** Input of a requirement, its format and the alternative flows (UC-1). */
final class RequirementEditorForm extends VBox {

    private final ComboBox<FormatChoice> formatChoice = new ComboBox<>();
    private final TextArea requirementText = new TextArea();
    private final FlowCheckBoxes flows;
    private final Button validate;
    private final Button generate;
    private final Label detected = Ui.hint("");

    RequirementEditorForm(List<FormatChoice> choices, Runnable onValidate, Runnable onGenerate, Runnable onClear,
            Consumer<GenerationOptions> onOptions) {
        super(8);
        formatChoice.setId("formatChoice");
        formatChoice.getItems().addAll(choices);
        formatChoice.getSelectionModel().selectFirst();
        requirementText.setId("requirementText");
        requirementText.setWrapText(true);
        requirementText.setPromptText("Type one EARS requirement or user story.");
        requirementText.getStyleClass().add("code");
        requirementText.setMinHeight(90);
        VBox.setVgrow(requirementText, Priority.ALWAYS);

        MenuButton examples = new MenuButton("Insert example");
        examples.setId("examples");
        for (ExampleCatalog.Example example : ExampleCatalog.examples()) {
            MenuItem item = new MenuItem(example.name());
            item.setOnAction(e -> {
                formatChoice.getSelectionModel().selectFirst();
                setText(example.text());
            });
            examples.getItems().add(item);
        }

        this.flows = new FlowCheckBoxes("flow", () -> onOptions.accept(getOptions()));
        VBox flowBox = new VBox(6, Ui.heading("Alternative flows"), flows);
        flowBox.getStyleClass().add("panel");

        validate = Ui.button("validate", "Validate", onValidate);
        generate = Ui.primary("generate", "Generate scenarios", onGenerate);
        Button clear = Ui.button("clear", "Clear", onClear);
        detected.setId("detected");
        getChildren().addAll(Ui.heading("Requirement input"),
                Ui.row(new Label("Format:"), formatChoice, Ui.spacer(), examples), requirementText, flowBox,
                Ui.row(validate, generate, clear, Ui.spacer(), Ui.hint("Ctrl+Enter generates")), detected);
    }

    String getText() {
        return requirementText.getText();
    }

    void setText(String text) {
        requirementText.setText(text);
    }

    FormatChoice getSelectedFormat() {
        return formatChoice.getValue();
    }

    void selectFormat(FormatChoice choice) {
        formatChoice.setValue(choice);
    }

    GenerationOptions getOptions() {
        return flows.getOptions();
    }

    void setOptions(GenerationOptions options) {
        flows.setOptions(options);
    }

    void setBusy(boolean busy) {
        validate.setDisable(busy);
        generate.setDisable(busy);
    }

    void setDetected(String text) {
        detected.setText(text);
    }

    void focusText() {
        requirementText.requestFocus();
        requirementText.positionCaret(requirementText.getLength());
    }
}
