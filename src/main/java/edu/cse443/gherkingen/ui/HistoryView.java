package edu.cse443.gherkingen.ui;

import edu.cse443.gherkingen.domain.FormatChoice;
import edu.cse443.gherkingen.domain.RecordSummary;
import edu.cse443.gherkingen.domain.RequirementFormat;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

/** Lists, searches, reloads and deletes stored generations (UC-9). */
final class HistoryView extends VBox {

    private static final DateTimeFormatter TIME =
            DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm").withZone(ZoneId.systemDefault());

    private final TextField query = new TextField();
    private final ComboBox<FormatChoice> format = new ComboBox<>();
    private final TableView<RecordSummary> table = new TableView<>();
    private final Label state = Ui.hint("");
    private final BiConsumer<String, RequirementFormat> onSearch;

    HistoryView(List<FormatChoice> choices, BiConsumer<String, RequirementFormat> onSearch,
            Consumer<RecordSummary> onReload, Consumer<RecordSummary> onDelete, Runnable onBack) {
        super(10);
        this.onSearch = onSearch;
        getStyleClass().add("page");
        query.setId("historyQuery");
        query.setPromptText("Search requirements…");
        HBox.setHgrow(query, Priority.ALWAYS);
        query.textProperty().addListener((o, old, text) -> refresh());
        format.setId("historyFormat");
        format.getItems().addAll(choices);
        format.setConverter(new StringConverter<>() {
            @Override
            public String toString(FormatChoice choice) {
                return choice == null || choice.format().isEmpty() ? "All formats" : choice.toString();
            }

            @Override
            public FormatChoice fromString(String text) {
                return null;
            }
        });
        format.getSelectionModel().selectFirst();
        format.valueProperty().addListener((o, old, value) -> refresh());

        table.setId("historyTable");
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        add("Date", 130, 150, r -> TIME.format(r.generatedAt()));
        add("ID", 85, 110, RecordSummary::requirementId);
        add("Requirement", 280, 5000, RecordSummary::requirementText);
        add("Feature", 170, 420, RecordSummary::featureName);
        add("Scenarios", 80, 100, r -> String.valueOf(r.scenarioCount()));
        add("Imported from", 110, 260, r -> r.collectionName() == null ? "" : r.collectionName());
        VBox.setVgrow(table, Priority.ALWAYS);

        Button reload = Ui.primary("reload", "Reload",
                () -> onReload.accept(table.getSelectionModel().getSelectedItem()));
        reload.disableProperty().bind(table.getSelectionModel().selectedItemProperty().isNull());
        Button delete = Ui.button("deleteRecord", "Delete…",
                () -> onDelete.accept(table.getSelectionModel().getSelectedItem()));
        delete.disableProperty().bind(table.getSelectionModel().selectedItemProperty().isNull());
        getChildren().addAll(Ui.heading("Generation history"), Ui.row(query, format), table,
                Ui.row(reload, delete, state, Ui.spacer(), Ui.button("backFromHistory", "Back to editor", onBack)));
    }

    private void add(String name, double min, double max, Function<RecordSummary, String> value) {
        TableColumn<RecordSummary, String> column = new TableColumn<>(name);
        column.setMinWidth(min);
        column.setMaxWidth(max);
        column.setCellValueFactory(c -> new ReadOnlyStringWrapper(value.apply(c.getValue())));
        column.setSortable(false);
        table.getColumns().add(column);
    }

    /** Asks the controller to search again with the current filter. */
    void refresh() {
        onSearch.accept(query.getText(), format.getValue().format().orElse(null));
    }

    void show(List<RecordSummary> records, boolean enabled) {
        table.setPlaceholder(new Label(enabled ? "No stored generation matches."
                : "History storage is off or unavailable. You can switch it on under Options."));
        table.getItems().setAll(records);
        state.setText(records.size() + (records.size() == 1 ? " record" : " records") + " · history storage: "
                + (enabled ? "enabled" : "off"));
    }
}
