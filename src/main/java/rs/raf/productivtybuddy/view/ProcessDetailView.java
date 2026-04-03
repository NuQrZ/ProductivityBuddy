package rs.raf.productivtybuddy.view;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.util.Duration;
import rs.raf.productivtybuddy.controller.ProcessDetailController;
import rs.raf.productivtybuddy.model.ProcessEntry;

import static rs.raf.productivtybuddy.utilities.FormatUtility.formatSeconds;
import static rs.raf.productivtybuddy.utilities.FormatUtility.formatSize;

public class ProcessDetailView {

    private final BorderPane root = new BorderPane();

    private final Button backButton = new Button("← Back");

    private final Label originalNameLabel = new Label();
    private final Label aliasValueLabel = new Label();
    private final Label filePathLabel = new Label();
    private final Label categoryValueLabel = new Label();
    private final Label cpuValueLabel = new Label();
    private final Label ramValueLabel = new Label();
    private final Label trackedTimeValueLabel = new Label();
    private final Label rankValueLabel = new Label();
    private final Label frozenValueLabel = new Label();

    private final TextField aliasField = new TextField();
    private final Button applyAliasButton = new Button("Apply Alias");

    private final ComboBox<String> categoryComboBox = new ComboBox<>();
    private final Button applyCategoryButton = new Button("Apply Category");

    private final CheckBox freezeTrackingCheckBox = new CheckBox("Freeze Tracking");
    private final Button killProcessButton = new Button("Kill Process");

    private final ProcessDetailController processDetailController;

    private final String processName;
    private final long startTime;
    private Timeline refreshTimeline;
    private ProcessEntry processEntry;
    private Runnable onBack;

    public ProcessDetailView(ProcessDetailController processDetailController, String processName, long startTime, int rank) {
        this.processDetailController = processDetailController;
        this.processName = processName;
        this.startTime = startTime;

        this.processEntry = processDetailController.getProcess(processName, startTime);

        buildTop();
        buildCenter();

        categoryComboBox.setItems(processDetailController.getDistinctCategories());

        rankValueLabel.setText(String.valueOf(rank));
        originalNameLabel.setText(processEntry.getOriginalName());
        aliasValueLabel.setText(processEntry.getAliasName());
        filePathLabel.setText(processEntry.getFilePath());
        categoryValueLabel.setText(processEntry.getCategory());
        cpuValueLabel.setText(String.format("%.2f", processEntry.getCpuUsage()));
        ramValueLabel.setText(formatSize(processEntry.getMemoryUsage()));
        trackedTimeValueLabel.setText(formatSeconds(processEntry.getTrackedTimeSeconds()));
        frozenValueLabel.setText(String.valueOf(processEntry.getTrackingFrozen()));
        freezeTrackingCheckBox.setSelected(processEntry.getTrackingFrozen());

        aliasField.setText(processEntry.getAliasName());
        categoryComboBox.setValue(processEntry.getCategory());

        backButton.setOnAction(e -> {
            if (onBack != null) {
                refreshTimeline.stop();
                onBack.run();
            }
        });

        applyAliasButton.setOnAction(e -> {
            processDetailController.updateProcessAliasName(processEntry, aliasField.getText());
            aliasValueLabel.setText(aliasField.getText());
        });

        applyCategoryButton.setOnAction(e -> {
            String selectedCategory = categoryComboBox.getValue();

            if (selectedCategory == null || selectedCategory.isBlank()) {
                Alert alert = new Alert(Alert.AlertType.ERROR, "Category must not be empty value");
                alert.show();
                return;
            }

            processDetailController.updateProcessCategory(processEntry, categoryComboBox.getValue());
            categoryValueLabel.setText(categoryComboBox.getValue());
        });

        freezeTrackingCheckBox.setOnAction(e -> {
            processDetailController.updateIsTrackingFrozen(processEntry.getOriginalName(), processEntry.getStartTime(), freezeTrackingCheckBox.isSelected());
            processEntry.setTrackingFrozen(freezeTrackingCheckBox.isSelected());
            frozenValueLabel.setText(String.valueOf(processEntry.getTrackingFrozen()));
        });

        killProcessButton.setOnAction(e -> {
            processDetailController.killProcess(processEntry.getProcessId());
            backButton.fire();
        });

        refreshTimeline = new Timeline(
                new KeyFrame(Duration.seconds(1), e -> refreshData())
        );
        refreshTimeline.setCycleCount(Timeline.INDEFINITE);
        refreshTimeline.play();
    }

    private void buildTop() {
        HBox topBar = new HBox(10, backButton, new Label("Process Details"));
        topBar.setAlignment(Pos.BASELINE_LEFT);
        topBar.setPadding(new Insets(12));
        root.setTop(topBar);
    }

    private void buildCenter() {
        VBox content = new VBox(16);
        content.setPadding(new Insets(16));

        GridPane infoGrid = buildInfoGrid();
        Separator separator = new Separator();
        VBox editBox = buildEditBox();

        content.getChildren().addAll(infoGrid, separator, editBox);
        root.setCenter(content);
    }

    private GridPane buildInfoGrid() {
        GridPane grid = new GridPane();
        grid.setHgap(14);
        grid.setVgap(12);

        addRow(grid, 0, "Process Rank:", rankValueLabel);
        addRow(grid, 1, "Original Name:", originalNameLabel);
        addRow(grid, 2, "Alias:", aliasValueLabel);
        addRow(grid, 3, "File Path:", filePathLabel);
        addRow(grid, 4, "Category:", categoryValueLabel);
        addRow(grid, 5, "CPU Usage:", cpuValueLabel);
        addRow(grid, 6, "RAM Usage:", ramValueLabel);
        addRow(grid, 7, "Tracked Time:", trackedTimeValueLabel);
        addRow(grid, 8, "Tracking Frozen:", frozenValueLabel);

        return grid;
    }

    private void addRow(GridPane grid, int row, String labelText, Label valueLabel) {
        Label label = new Label(labelText);
        grid.add(label, 0, row);
        grid.add(valueLabel, 1, row);
    }

    private VBox buildEditBox() {
        VBox box = new VBox(12);

        Label title = new Label("Edit Process");

        aliasField.setPromptText("Enter alias name");

        HBox aliasRow = new HBox(10,
                new Label("Alias:"),
                aliasField,
                applyAliasButton
        );
        aliasRow.setAlignment(Pos.BASELINE_CENTER);
        HBox.setHgrow(aliasField, Priority.ALWAYS);

        categoryComboBox.setPrefWidth(200);

        HBox categoryRow = new HBox(10,
                new Label("Category:"),
                categoryComboBox,
                applyCategoryButton
        );
        categoryRow.setAlignment(Pos.BASELINE_CENTER);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox actionsRow = new HBox(10,
                freezeTrackingCheckBox,
                spacer,
                killProcessButton
        );
        actionsRow.setAlignment(Pos.BASELINE_CENTER);

        box.getChildren().addAll(title, aliasRow, categoryRow, actionsRow);
        return box;
    }

    private void refreshData() {
        ProcessEntry processEntry = processDetailController.getProcess(processName, startTime);

        if (processEntry == null) {
            refreshTimeline.stop();
            backButton.fire();
            return;
        }

        this.processEntry = processEntry;

        originalNameLabel.setText(processEntry.getOriginalName());
        aliasValueLabel.setText(processEntry.getAliasName());
        filePathLabel.setText(processEntry.getFilePath());
        categoryValueLabel.setText(processEntry.getCategory());
        cpuValueLabel.setText(String.format("%.2f", processEntry.getCpuUsage()));
        ramValueLabel.setText(formatSize(processEntry.getMemoryUsage()));
        trackedTimeValueLabel.setText(formatSeconds(processEntry.getTrackedTimeSeconds()));
        frozenValueLabel.setText(String.valueOf(processEntry.getTrackingFrozen()));

        aliasField.setText(processEntry.getAliasName());
        categoryComboBox.setValue(processEntry.getCategory());
        freezeTrackingCheckBox.setSelected(processEntry.getTrackingFrozen());
    }

    public Parent getRoot() {
        return root;
    }

    public void setOnBack(Runnable onBack) {
        this.onBack = onBack;
    }
}