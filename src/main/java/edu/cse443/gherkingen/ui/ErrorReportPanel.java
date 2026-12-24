package edu.cse443.gherkingen.ui;

import edu.cse443.gherkingen.domain.ProcessingError;
import java.util.List;
import java.util.Locale;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/** Shows errors and warnings with stage, input, reason and correction (UC-8, FR-43). */
final class ErrorReportPanel extends VBox {

    private final VBox list = new VBox(10);
    private final List<String> stageNames;

    ErrorReportPanel(List<String> stageNames, Runnable onEdit, Runnable onShowPatterns) {
        super(8);
        setId("errorReport");
        this.stageNames = stageNames;
        ScrollPane scroll = new ScrollPane(list);
        scroll.setFitToWidth(true);
        scroll.setPrefViewportHeight(210);
        scroll.getStyleClass().add("plain-scroll");
        VBox.setVgrow(scroll, Priority.ALWAYS);
        getChildren().addAll(Ui.heading("Error report"), scroll,
                Ui.row(Ui.primary("editRequirement", "Edit requirement", onEdit),
                        Ui.button("showPatterns", "Show requirement patterns", onShowPatterns),
                        Ui.button("dismiss", "Dismiss", this::hide)));
        hide();
    }

    void show(List<ProcessingError> errors) {
        list.getChildren().clear();
        for (ProcessingError error : errors) {
            list.getChildren().add(card(error));
        }
        Ui.show(this, !errors.isEmpty());
    }

    void hide() {
        Ui.show(this, false);
    }

    private VBox card(ProcessingError error) {
        Label badge = new Label(error.isWarning() ? "WARNING"
                : error.errorClass().displayName().toUpperCase(Locale.ENGLISH));
        badge.getStyleClass().addAll("badge", error.isWarning() ? "badge-warning" : "badge-error");
        Label title = Ui.heading(error.code().title());

        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(6);
        ColumnConstraints names = new ColumnConstraints(170);
        ColumnConstraints values = new ColumnConstraints();
        values.setHgrow(Priority.ALWAYS);
        grid.getColumnConstraints().addAll(names, values);
        int stage = stageNames.indexOf(error.stageName());
        addRow(grid, 0, "Stage", error.stageName()
                + (stage < 0 ? "" : " (stage " + (stage + 1) + " of " + stageNames.size() + ")"));
        addRow(grid, 1, "Problematic input", error.problematicInput());
        addRow(grid, 2, "Reason", error.reason());
        addRow(grid, 3, "Suggested correction", error.suggestedAction());

        VBox card = new VBox(8, Ui.row(badge, title), grid);
        card.getStyleClass().addAll("error-card", error.isWarning() ? "warning-card" : "input-card");
        return card;
    }

    private void addRow(GridPane grid, int row, String name, String value) {
        Label key = new Label(name);
        key.getStyleClass().add("key");
        Label text = new Label(value);
        text.setWrapText(true);
        text.setMinHeight(USE_PREF_SIZE);
        grid.addRow(row, key, text);
    }
}
