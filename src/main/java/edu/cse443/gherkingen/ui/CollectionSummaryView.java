package edu.cse443.gherkingen.ui;

import edu.cse443.gherkingen.app.CollectionResult;
import edu.cse443.gherkingen.app.GenerationResult;
import edu.cse443.gherkingen.domain.ProcessingError;
import java.util.function.Consumer;
import java.util.function.Function;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/** Lists the result of each requirement of an imported collection (FR-47). */
final class CollectionSummaryView extends VBox {

    private final Label title = Ui.heading("Imported collection");
    private final Label numbers = Ui.hint("");
    private final TableView<GenerationResult> table = new TableView<>();
    private final Button exportAll;

    CollectionSummaryView(Consumer<GenerationResult> onOpen, Runnable onExportAll, Runnable onBack) {
        super(10);
        getStyleClass().add("page");
        numbers.setId("collectionNumbers");
        table.setId("collectionTable");
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        add("ID", 85, 110, r -> r.requirement().getId());
        add("Format", 90, 120, r -> r.requirement().getFormat() == null ? "Unknown"
                : r.requirement().getFormat().displayName());
        add("Requirement", 300, 5000, r -> r.requirement().getRawText());
        add("Result", 250, 420, CollectionSummaryView::resultText);
        VBox.setVgrow(table, Priority.ALWAYS);
        table.setRowFactory(t -> {
            TableRow<GenerationResult> row = new TableRow<>();
            row.setOnMouseClicked(e -> {
                if (e.getClickCount() == 2 && !row.isEmpty()) {
                    onOpen.accept(row.getItem());
                }
            });
            return row;
        });
        Button open = Ui.button("openSelected", "Open selected",
                () -> onOpen.accept(table.getSelectionModel().getSelectedItem()));
        open.disableProperty().bind(table.getSelectionModel().selectedItemProperty().isNull());
        exportAll = Ui.primary("exportAll", "Export all as .feature files…", onExportAll);
        getChildren().addAll(title, numbers, table,
                Ui.row(open, exportAll, Ui.spacer(), Ui.button("backFromCollection", "Back to editor", onBack)));
    }

    private void add(String name, double min, double max, Function<GenerationResult, String> value) {
        TableColumn<GenerationResult, String> column = new TableColumn<>(name);
        column.setMinWidth(min);
        column.setMaxWidth(max);
        column.setCellValueFactory(c -> new ReadOnlyStringWrapper(value.apply(c.getValue())));
        column.setCellFactory(c -> new TraceabilityView.WrappingCell<>());
        table.getColumns().add(column);
    }

    static String resultText(GenerationResult r) {
        if (r.isSuccess()) {
            int n = r.feature().scenarios().size();
            return "✓ " + n + (n == 1 ? " scenario" : " scenarios") + (r.errors().isEmpty() ? "" : " (warning)");
        }
        ProcessingError error = r.errors().stream().filter(e -> !e.isWarning()).findFirst().orElseThrow();
        return "✗ " + error.errorClass().displayName() + ": " + error.code().title().toLowerCase(java.util.Locale.ENGLISH);
    }

    void show(CollectionResult result) {
        title.setText("Imported collection: " + result.sourceFile());
        numbers.setText(result.results().size() + (result.isPartial() ? " of " + result.total() : "")
                + " requirements · " + result.succeeded() + " generated · " + result.failed() + " failed · "
                + result.scenarioCount() + " scenarios" + (result.isPartial() ? " · import was stopped" : ""));
        table.getItems().setAll(result.results());
        if (!result.results().isEmpty()) {
            table.getSelectionModel().selectFirst();
        }
        exportAll.setDisable(result.succeeded() == 0);
    }
}
