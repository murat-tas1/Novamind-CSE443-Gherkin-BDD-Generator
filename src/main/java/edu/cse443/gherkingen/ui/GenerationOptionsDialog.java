package edu.cse443.gherkingen.ui;

import edu.cse443.gherkingen.domain.AppSettings;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Dialog;
import javafx.scene.layout.VBox;
import javafx.stage.Window;

/** Lets the user choose alternative flows and history storage (UC-10). */
final class GenerationOptionsDialog extends Dialog<AppSettings> {

    GenerationOptionsDialog(Window owner, AppSettings settings) {
        initOwner(owner);
        setTitle("Generation options");
        FlowCheckBoxes flows = new FlowCheckBoxes("option", () -> { });
        flows.setPrefWrapLength(420);
        flows.setOptions(settings.options());
        CheckBox history = new CheckBox("Store generated scenarios in the history");
        history.setId("optionHistory");
        history.setSelected(settings.historyEnabled());
        VBox content = new VBox(12, Ui.heading("Alternative flows"),
                Ui.hint("The normal flow is always generated. The options also apply to imported collections."), flows,
                Ui.heading("History"), history);
        content.setPrefWidth(460);
        getDialogPane().setContent(content);
        getDialogPane().getStylesheets().add(getClass().getResource("/styles.css").toExternalForm());
        ButtonType save = new ButtonType("Save", ButtonBar.ButtonData.OK_DONE);
        getDialogPane().getButtonTypes().addAll(save, ButtonType.CANCEL);
        setResultConverter(button -> button == save
                ? settings.withOptions(flows.getOptions()).withHistoryEnabled(history.isSelected()) : null);
    }
}
