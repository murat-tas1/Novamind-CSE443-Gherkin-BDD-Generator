package edu.cse443.gherkingen.ui;

import edu.cse443.gherkingen.app.BackgroundRunner;
import edu.cse443.gherkingen.app.CollectionResult;
import edu.cse443.gherkingen.app.CollectionTask;
import edu.cse443.gherkingen.app.ExampleCatalog;
import edu.cse443.gherkingen.app.GenerationResult;
import edu.cse443.gherkingen.app.GenerationService;
import edu.cse443.gherkingen.app.HistoryService;
import edu.cse443.gherkingen.app.OptionsService;
import edu.cse443.gherkingen.app.ValidationResult;
import edu.cse443.gherkingen.domain.AppSettings;
import edu.cse443.gherkingen.domain.FormatChoice;
import edu.cse443.gherkingen.domain.GenerationOptions;
import edu.cse443.gherkingen.domain.GenerationRecord;
import edu.cse443.gherkingen.domain.GherkinFeature;
import edu.cse443.gherkingen.domain.ProcessingError;
import edu.cse443.gherkingen.domain.RecordSummary;
import edu.cse443.gherkingen.domain.Requirement;
import edu.cse443.gherkingen.domain.RequirementFormat;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Collectors;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.SplitPane;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.ToolBar;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

/**
 * Receives all user events, calls the services in the background and shows their results. All methods run
 * on the JavaFX Application Thread.
 */
public final class MainController {

    private static final Logger LOG = Logger.getLogger(MainController.class.getName());

    private final Stage stage;
    private final GenerationService generationService;
    private final HistoryService historyService;
    private final OptionsService optionsService;
    private final BackgroundRunner runner;

    private final BorderPane root = new BorderPane();
    private final RequirementEditorForm editor;
    private final ErrorReportPanel errorPanel;
    private final ScenarioView scenarioView;
    private final TraceabilityView traceabilityView;
    private final CollectionSummaryView collectionView;
    private final HistoryView historyView;
    private final TabPane tabs = new TabPane();
    private final Tab gherkinTab = new Tab("Gherkin");
    private final Tab traceTab = new Tab("Traceability");
    private final SplitPane editorPage;
    private final Label status = new Label();
    private final ProgressBar progress = new ProgressBar(0);
    private final Button stopImport;
    private final Button importButton;

    private GherkinFeature currentFeature;
    private CollectionResult currentCollection;
    private CollectionTask runningImport;
    private int busyTasks;
    private long historyRequest;

    /** Creates the controller and its views. */
    public MainController(Stage stage, GenerationService generationService, HistoryService historyService,
            OptionsService optionsService, BackgroundRunner runner) {
        this.stage = stage;
        this.generationService = generationService;
        this.historyService = historyService;
        this.optionsService = optionsService;
        this.runner = runner;

        editor = new RequirementEditorForm(generationService.formatChoices(), this::onValidate, this::onGenerate,
                this::onClear, optionsService::save);
        editor.setOptions(optionsService.getOptions());
        errorPanel = new ErrorReportPanel(generationService.stageNames(), this::onEditRequirement, this::onHelp);
        scenarioView = new ScenarioView(this::onExport, () -> setStatus("The Gherkin text is on the clipboard."));
        traceabilityView = new TraceabilityView(() -> tabs.getSelectionModel().select(gherkinTab),
                this::onExportTrace);
        collectionView = new CollectionSummaryView(this::openResult, this::onExportAll, this::showEditor);
        historyView = new HistoryView(generationService.formatChoices(), this::searchHistory, this::reload,
                this::delete, this::showEditor);

        gherkinTab.setContent(scenarioView);
        traceTab.setContent(traceabilityView);
        tabs.setId("tabs");
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        tabs.getTabs().addAll(gherkinTab, traceTab);
        VBox inputPane = new VBox(12, editor, errorPanel);
        VBox.setVgrow(editor, javafx.scene.layout.Priority.ALWAYS);
        StackPane left = new StackPane(inputPane, traceabilityView.getSourcePane());
        left.getStyleClass().add("page");
        Ui.show(traceabilityView.getSourcePane(), false);
        tabs.getSelectionModel().selectedItemProperty().addListener((o, old, tab) -> {
            Ui.show(inputPane, tab == gherkinTab);
            Ui.show(traceabilityView.getSourcePane(), tab == traceTab);
        });
        editorPage = new SplitPane(left, tabs);
        editorPage.setDividerPositions(0.46);

        importButton = Ui.button("import", "Import file…", this::onImport);
        ToolBar toolBar = new ToolBar(importButton, Ui.button("history", "History", this::onOpenHistory),
                Ui.button("options", "Options", this::onOptions), Ui.button("help", "Help", this::onHelp));
        stopImport = Ui.button("stopImport", "Stop import", () -> {
            if (runningImport != null) {
                runningImport.stop();
            }
        });
        status.setId("status");
        HBox statusBar = Ui.row(status, Ui.spacer(), progress, stopImport);
        statusBar.getStyleClass().add("status-bar");
        Ui.show(progress, false);
        Ui.show(stopImport, false);
        root.setTop(toolBar);
        root.setCenter(editorPage);
        root.setBottom(statusBar);
        setStatus("Ready");
    }

    /** Returns the root of the main window. */
    public Parent getView() {
        return root;
    }

    /** Shows the first example, and a message if something went wrong during start-up. */
    public void showStartup(String notice) {
        editor.setText(ExampleCatalog.examples().get(0).text());
        if (!notice.isEmpty()) {
            alert(Alert.AlertType.WARNING, "History", notice);
        }
    }

    // ---------------------------------------------------------------- generate and validate

    /** Generates scenarios for the text in the editor. */
    public void onGenerate() {
        if (busyTasks > 0 || root.getCenter() != editorPage) {
            return;
        }
        run(generationService.generateAsync(editor.getText(), editor.getSelectedFormat(), editor.getOptions()),
                this::showResult);
    }

    /** Validates the text in the editor without generating scenarios. */
    public void onValidate() {
        String text = editor.getText();
        FormatChoice format = editor.getSelectedFormat();
        run(runner.run(() -> generationService.validate(text, format)), this::showValidation);
    }

    private void showValidation(ValidationResult result) {
        clearOutput();
        errorPanel.show(result.errors());
        describe(result.requirement());
        if (result.isValid()) {
            scenarioView.showMessage("The requirement is valid.\nPress Generate scenarios to continue.");
            setStatus("Valid · " + stages(result.completedStages(), false));
        } else {
            scenarioView.showMessage("No scenarios generated.\nFix the input error to continue.");
            setStatus("Processing stopped · " + stages(result.completedStages(), true));
        }
    }

    private void showResult(GenerationResult result) {
        if (!result.isSuccess()) {
            clearOutput();
            describe(result.requirement());
            showErrors(result.errors());
            setStatus("Processing stopped · " + stages(result.completedStages(), true));
            return;
        }
        describe(result.requirement());
        errorPanel.show(result.errors());
        showFeature(result.requirement().getId(), result.requirement().getRawText(), result.syntaxTree(),
                result.feature(), result.gherkinText());
        setStatus((result.notice().isEmpty() ? "Ready" : result.notice()) + " · Last generation: "
                + String.format(java.util.Locale.ENGLISH, "%.2f s", result.millis() / 1000.0) + " · "
                + stages(result.completedStages(), false));
    }

    private void showErrors(List<ProcessingError> errors) {
        errorPanel.show(errors);
        scenarioView.showMessage("No scenarios generated.\n" + (errors.stream()
                .anyMatch(e -> e.errorClass() == edu.cse443.gherkingen.domain.ErrorClass.GENERATION_ERROR)
                ? "The error report explains the problem." : "Fix the input error to continue."));
    }

    private void showFeature(String id, String text, edu.cse443.gherkingen.domain.RequirementNode tree,
            GherkinFeature feature, String gherkinText) {
        currentFeature = feature;
        scenarioView.show(gherkinText, feature);
        traceabilityView.show(id, text, tree, feature);
    }

    private void clearOutput() {
        currentFeature = null;
        scenarioView.clear();
        traceabilityView.clear();
        tabs.getSelectionModel().select(gherkinTab);
    }

    private void describe(Requirement requirement) {
        editor.setDetected(requirement == null ? "" : "Format: " + requirement.describe() + " · Requirement ID: "
                + requirement.getId());
    }

    /** Returns "Syntax ✓ Tokens ✓ Structure ✗" for the completed stages. */
    private String stages(List<String> completed, boolean failed) {
        List<String> names = generationService.stageNames();
        String done = completed.stream().map(s -> s + " ✓").collect(Collectors.joining("  "));
        return failed && completed.size() < names.size() ? (done + "  " + names.get(completed.size()) + " ✗").trim() : done;
    }

    private void onClear() {
        editor.setText("");
        editor.setDetected("");
        errorPanel.hide();
        clearOutput();
        editor.focusText();
        setStatus("Ready");
    }

    private void onEditRequirement() {
        errorPanel.hide();
        editor.focusText();
    }

    // ---------------------------------------------------------------- collections

    /** Imports a requirement collection. */
    public void onImport() {
        if (busyTasks > 0) {
            return;
        }
        ImportDialog.choose(stage, optionsService.getSettings().lastImportFolder()).ifPresent(this::importFile);
    }

    void importFile(Path file) {
        rememberFolder(file.toAbsolutePath().getParent(), true);
        CollectionTask task = generationService.importCollection(file, editor.getOptions());
        runningImport = task;
        progress.progressProperty().bind(task.progressProperty());
        Ui.show(progress, true);
        Ui.show(stopImport, true);
        task.messageProperty().addListener((o, old, message) -> setStatus(message));
        run(task, result -> {
            currentCollection = result;
            collectionView.show(result);
            root.setCenter(collectionView);
            setStatus("Import finished");
        });
    }

    private void endImport() {
        runningImport = null;
        progress.progressProperty().unbind();
        Ui.show(progress, false);
        Ui.show(stopImport, false);
    }

    private void openResult(GenerationResult result) {
        showEditor();
        editor.selectFormat(FormatChoice.AUTO_DETECT);
        editor.setText(result.requirement().getRawText());
        showResult(result);
    }

    private void onExportAll() {
        List<GherkinFeature> features = currentCollection.results().stream().filter(GenerationResult::isSuccess)
                .map(GenerationResult::feature).collect(Collectors.toList());
        ExportDialog.chooseFolder(stage, optionsService.getSettings().lastExportFolder()).ifPresent(folder -> {
            rememberFolder(folder, false);
            run(runner.run(() -> generationService.exportAll(features, folder)),
                    files -> setStatus(files.size() + " feature files written to " + folder));
        });
    }

    // ---------------------------------------------------------------- export

    /** Exports the shown feature. */
    public void onExport() {
        GherkinFeature feature = currentFeature;
        ExportDialog.chooseFile(stage, optionsService.getSettings().lastExportFolder(),
                generationService.proposedFileName(feature), "Feature file", ".feature").ifPresent(target -> {
                    rememberFolder(target.toAbsolutePath().getParent(), false);
                    run(runner.run(() -> generationService.export(feature, target)),
                            file -> setStatus("Exported to " + file));
                });
    }

    private void onExportTrace() {
        GherkinFeature feature = currentFeature;
        String name = generationService.proposedFileName(feature).replaceFirst("\\.[^.]+$", "_trace.csv");
        ExportDialog.chooseFile(stage, optionsService.getSettings().lastExportFolder(), name, "Trace report", ".csv")
                .ifPresent(target -> {
                    rememberFolder(target.toAbsolutePath().getParent(), false);
                    run(runner.run(() -> generationService.exportTrace(feature, target)),
                            file -> setStatus("Trace report written to " + file));
                });
    }

    private void rememberFolder(Path folder, boolean forImport) {
        AppSettings settings = optionsService.getSettings();
        optionsService.saveSettings(forImport ? settings.withLastImportFolder(folder.toString())
                : settings.withLastExportFolder(folder.toString()));
    }

    // ---------------------------------------------------------------- history

    /** Opens the history. */
    public void onOpenHistory() {
        root.setCenter(historyView);
        historyView.refresh();
    }

    private void searchHistory(String query, RequirementFormat format) {
        long request = ++historyRequest;
        run(runner.run(() -> historyService.search(query, format)), records -> {
            // Only the answer to the latest keystroke counts.
            if (request == historyRequest) {
                historyView.show(records, historyService.isEnabled());
            }
        });
    }

    private void reload(RecordSummary summary) {
        run(runner.run(() -> historyService.load(summary.recordId())), this::showRecord);
    }

    private void showRecord(GenerationRecord record) {
        showEditor();
        editor.selectFormat(FormatChoice.of(record.format()));
        editor.setText(record.requirementText());
        editor.setOptions(record.options());
        optionsService.save(record.options());
        editor.setDetected("Format: " + record.format().displayName() + (record.earsPattern() == null ? ""
                : ", " + record.earsPattern().displayName()) + " · Requirement ID: " + record.requirementId());
        errorPanel.show(record.warnings());
        showFeature(record.requirementId(), record.requirementText(), record.syntaxTree(), record.features().get(0),
                record.gherkinText());
        tabs.getSelectionModel().select(gherkinTab);
        setStatus("Reloaded from the history");
    }

    private void delete(RecordSummary summary) {
        Alert question = new Alert(Alert.AlertType.CONFIRMATION, "Delete the record of " + summary.requirementId() + " \""
                + summary.featureName() + "\"? This cannot be undone.", ButtonType.OK, ButtonType.CANCEL);
        question.setHeaderText(null);
        question.initOwner(stage);
        if (question.showAndWait().filter(b -> b == ButtonType.OK).isPresent()) {
            run(runner.run(() -> {
                historyService.delete(summary.recordId());
                return true;
            }), done -> historyView.refresh());
        }
    }

    // ---------------------------------------------------------------- options, help, window

    private void onOptions() {
        Optional<AppSettings> changed =
                new GenerationOptionsDialog(stage, optionsService.getSettings()).showAndWait();
        changed.ifPresent(settings -> run(runner.run(() -> optionsService.saveSettings(settings)), message -> {
            GenerationOptions options = settings.options();
            editor.setOptions(options);
            setStatus(message.isEmpty() ? "Options saved" : message);
            if (root.getCenter() == historyView) {
                historyView.refresh();
            }
        }));
    }

    private void onHelp() {
        new HelpDialog(stage).showAndWait();
    }

    private void showEditor() {
        root.setCenter(editorPage);
    }

    /** Asks for confirmation if work is running, then stores the window size. Returns whether to close. */
    public boolean confirmClose() {
        if (busyTasks > 0) {
            Alert question = new Alert(Alert.AlertType.CONFIRMATION, "Requirements are still being processed. Quit anyway?",
                    ButtonType.OK, ButtonType.CANCEL);
            question.setHeaderText(null);
            question.initOwner(stage);
            if (question.showAndWait().filter(b -> b == ButtonType.OK).isEmpty()) {
                return false;
            }
        }
        if (runningImport != null) {
            runningImport.stop();
        }
        Node scene = root;
        optionsService.saveSettings(optionsService.getSettings().withOptions(editor.getOptions())
                .withWindowSize(scene.getScene().getWidth(), scene.getScene().getHeight()));
        return true;
    }

    /** Shows a plain message after an unexpected exception; the text in the editor is kept. */
    public void showUnexpectedFault() {
        Platform.runLater(() -> alert(Alert.AlertType.ERROR, "Unexpected problem",
                "Something went wrong, but your text was kept. Details are in the log file."));
    }

    private <T> void run(Task<T> task, Consumer<T> onSuccess) {
        setBusy(1);
        task.setOnSucceeded(e -> {
            setBusy(-1);
            if (task == runningImport) {
                endImport();
            }
            onSuccess.accept(task.getValue());
        });
        task.setOnFailed(e -> {
            setBusy(-1);
            if (task == runningImport) {
                endImport();
            }
            showFailure(task.getException());
        });
    }

    private void showFailure(Throwable error) {
        LOG.log(Level.WARNING, "An operation failed", error);
        setStatus("The operation failed");
        if (error instanceof ProcessingError) {
            ProcessingError e = (ProcessingError) error;
            alert(Alert.AlertType.ERROR, e.code().title(), e.problematicInput() + "\n\n" + e.reason() + "\n"
                    + e.suggestedAction());
        } else if (error instanceof IOException) {
            alert(Alert.AlertType.ERROR, "File problem", "The file could not be written: " + reasonOf(error)
                    + "\n\nThe scenarios are still available. Choose another folder and try again.");
        } else if (error instanceof IllegalStateException) {
            alert(Alert.AlertType.ERROR, "Problem", error.getMessage());
        } else {
            showUnexpectedFault();
        }
    }

    private String reasonOf(Throwable error) {
        if (error instanceof java.nio.file.AccessDeniedException) {
            return "you have no write permission for this folder.";
        }
        if (error instanceof java.nio.file.NoSuchFileException) {
            return "the folder does not exist.";
        }
        return error.getMessage() == null ? "unknown reason." : error.getMessage();
    }

    private void setBusy(int change) {
        busyTasks += change;
        boolean busy = busyTasks > 0;
        editor.setBusy(busy);
        importButton.setDisable(busy);
    }

    private void setStatus(String text) {
        status.setText(text);
    }

    private void alert(Alert.AlertType type, String title, String text) {
        Alert alert = new Alert(type, text, ButtonType.OK);
        alert.setTitle(title);
        alert.setHeaderText(title);
        alert.initOwner(stage);
        alert.getDialogPane().setMinHeight(javafx.scene.layout.Region.USE_PREF_SIZE);
        alert.show();
    }
}
