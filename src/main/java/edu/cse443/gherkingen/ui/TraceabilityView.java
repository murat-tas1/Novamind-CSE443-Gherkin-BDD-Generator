package edu.cse443.gherkingen.ui;

import edu.cse443.gherkingen.domain.GherkinFeature;
import edu.cse443.gherkingen.domain.GherkinScenario;
import edu.cse443.gherkingen.domain.GherkinStep;
import edu.cse443.gherkingen.domain.RequirementNode;
import edu.cse443.gherkingen.domain.TraceLink;
import java.util.List;
import java.util.stream.Collectors;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;

/**
 * Shows from which requirement elements each step was derived (UC-6). The view has two parts: the table
 * itself and a source pane with the requirement text and its syntax tree.
 */
final class TraceabilityView extends VBox {

    private final ComboBox<GherkinScenario> scenarios = new ComboBox<>();
    private final TableView<GherkinStep> table = new TableView<>();
    private final Label summary = Ui.hint("");
    private final Button export;
    private final Label sourceTitle = Ui.heading("Source requirement");
    private final TextFlow source = new TextFlow();
    private final TextArea tree = new TextArea();
    private final VBox sourcePane;
    private String requirementText = "";

    TraceabilityView(Runnable onBack, Runnable onExportTrace) {
        super(8);
        scenarios.setId("traceScenario");
        scenarios.setMaxWidth(Double.MAX_VALUE);
        scenarios.valueProperty().addListener((o, old, scenario) -> showSteps(scenario));
        table.setId("traceTable");
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        table.setPlaceholder(new Label("Generate scenarios to see where each step comes from."));
        table.getColumns().add(column("#", 36, 36, s -> String.valueOf(s.position())));
        table.getColumns().add(column("Step", 180, 5000, s -> s.keyword().text() + " " + s.text()));
        table.getColumns().add(column("Derived from", 150, 5000, s -> s.traceLinks().stream().map(TraceLink::nodeType)
                .collect(Collectors.joining("\n"))));
        table.getSelectionModel().selectedItemProperty().addListener((o, old, step) -> highlight(step));
        VBox.setVgrow(table, Priority.ALWAYS);
        export = Ui.button("exportTrace", "Export trace (.csv)…", onExportTrace);
        getChildren().addAll(new Label("Scenario:"), scenarios, table,
                Ui.hint("Select a step to highlight the matching text in the source requirement."), summary,
                Ui.row(Ui.button("backToGherkin", "Back to Gherkin", onBack), export));

        source.setId("traceSource");
        source.getStyleClass().add("source-text");
        source.setMinHeight(100);
        tree.setId("syntaxTree");
        tree.setEditable(false);
        tree.getStyleClass().add("code");
        VBox.setVgrow(tree, Priority.ALWAYS);
        sourcePane = new VBox(8, sourceTitle, source, Ui.heading("Syntax tree"), tree);
        clear();
    }

    /** Returns the pane with the requirement text and the syntax tree. */
    VBox getSourcePane() {
        return sourcePane;
    }

    void show(String requirementId, String text, RequirementNode root, GherkinFeature feature) {
        requirementText = text;
        sourceTitle.setText("Source requirement — " + requirementId);
        tree.setText(SyntaxTreePrinter.print(root));
        scenarios.getItems().setAll(feature.scenarios());
        scenarios.getSelectionModel().selectFirst();
        export.setDisable(false);
    }

    void clear() {
        requirementText = "";
        sourceTitle.setText("Source requirement");
        tree.clear();
        scenarios.getItems().clear();
        table.getItems().clear();
        summary.setText("");
        export.setDisable(true);
        highlight(null);
    }

    private TableColumn<GherkinStep, String> column(String name, double min, double max,
            java.util.function.Function<GherkinStep, String> value) {
        TableColumn<GherkinStep, String> column = new TableColumn<>(name);
        column.setMinWidth(min);
        column.setMaxWidth(max);
        column.setSortable(false);
        column.setCellValueFactory(c -> new ReadOnlyStringWrapper(value.apply(c.getValue())));
        column.setCellFactory(c -> new WrappingCell<>());
        return column;
    }

    private void showSteps(GherkinScenario scenario) {
        List<GherkinStep> steps = scenario == null ? List.of() : scenario.steps();
        table.getItems().setAll(steps);
        summary.setText(scenario == null ? "" : "Scenario type: " + scenario.type().displayName() + " · " + steps.size()
                + " steps · " + steps.stream().filter(s -> !s.traceLinks().isEmpty()).count() + " / " + steps.size()
                + " traced");
        highlight(null);
    }

    private void highlight(GherkinStep step) {
        boolean[] marked = new boolean[requirementText.length()];
        if (step != null) {
            for (TraceLink link : step.traceLinks()) {
                for (int i = link.span().start(); i < Math.min(link.span().end(), marked.length); i++) {
                    marked[i] = true;
                }
            }
        }
        source.getChildren().clear();
        int from = 0;
        for (int i = 1; i <= marked.length; i++) {
            if (i == marked.length || marked[i] != marked[from]) {
                Text part = new Text(requirementText.substring(from, i));
                part.getStyleClass().addAll("code", marked[from] ? "source-marked" : "code-text");
                source.getChildren().add(part);
                from = i;
            }
        }
    }

    /** Table cell that wraps long texts. */
    static final class WrappingCell<S> extends TableCell<S, String> {
        private final Text text = new Text();

        WrappingCell() {
            text.wrappingWidthProperty().bind(widthProperty().subtract(14));
            text.getStyleClass().add("cell-text");
        }

        @Override
        protected void updateItem(String item, boolean empty) {
            super.updateItem(item, empty);
            text.setText(item);
            setGraphic(empty ? null : text);
        }
    }
}
