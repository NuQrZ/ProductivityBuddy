package rs.raf.productivtybuddy.view;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.property.SimpleLongProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.*;
import javafx.collections.transformation.SortedList;
import javafx.geometry.Insets;
import javafx.geometry.Side;
import javafx.scene.Parent;
import javafx.scene.chart.PieChart;
import javafx.scene.control.*;
import javafx.scene.control.cell.TextFieldTableCell;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.*;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import javafx.util.Duration;
import rs.raf.productivtybuddy.controller.CategoryViewController;
import rs.raf.productivtybuddy.controller.MainViewController;
import rs.raf.productivtybuddy.controller.ProcessDetailController;
import rs.raf.productivtybuddy.model.ProcessEntry;

import java.io.File;
import java.util.*;
import java.util.concurrent.ExecutionException;

import static rs.raf.productivtybuddy.utilities.FormatUtility.formatSeconds;
import static rs.raf.productivtybuddy.utilities.FormatUtility.formatSize;

public class MainView {

    private final BorderPane root = new BorderPane();

    private final Button saveButton = new Button("Save");
    private final Button loadButton = new Button("Load");
    private final Button shutdownButton = new Button("Shutdown");

    private final TableView<ProcessEntry> processTable = new TableView<>();

    private final TableColumn<ProcessEntry, Long> pidColumn = new TableColumn<>("PID");
    private final TableColumn<ProcessEntry, String> nameColumn = new TableColumn<>("Process Name");
    private final TableColumn<ProcessEntry, String> aliasColumn = new TableColumn<>("Alias");
    private final TableColumn<ProcessEntry, String> categoryColumn = new TableColumn<>("Category");
    private final TableColumn<ProcessEntry, Double> cpuColumn = new TableColumn<>("CPU %");
    private final TableColumn<ProcessEntry, Double> ramColumn = new TableColumn<>("RAM");
    private final TableColumn<ProcessEntry, Long> trackedTimeColumn = new TableColumn<>("Tracked Time");
    private final TableColumn<ProcessEntry, Boolean> frozenColumn = new TableColumn<>("Frozen");

    private final PieChart categoryPieChart = new PieChart();

    private final VBox summaryBox = new VBox(10);

    private final MainViewController mainViewController;
    private final Timeline refreshTimeLine;

    private final ObservableList<ProcessEntry> baseList = FXCollections.observableArrayList();
    private final Map<String, PieChart.Data> pieChartData = new HashMap<>();
    private final Map<String, Label> timeLabels = new HashMap<>();
    private final Map<String, HBox> summaryRows = new HashMap<>();

    public MainView(MainViewController mainViewController) {
        this.mainViewController = mainViewController;

        SortedList<ProcessEntry> sortedList = new SortedList<>(baseList);
        sortedList.comparatorProperty().bind(processTable.comparatorProperty());

        configureProcessTable();
        buildTop();
        buildCenter();

        processTable.setItems(sortedList);

        fillPieChart();

        refreshTimeLine = new Timeline(
                new KeyFrame(Duration.seconds(1), e -> refreshData())
        );
        refreshTimeLine.setCycleCount(Timeline.INDEFINITE);
        refreshTimeLine.play();
    }

    private void buildTop() {
        Label title = new Label("Productivity Buddy");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        ToolBar toolBar = new ToolBar(
                title,
                spacer,
                saveButton,
                loadButton,
                shutdownButton
        );

        shutdownButton.setOnAction(e -> new Thread(() -> {
            try {
                mainViewController.shutDown();
                Platform.exit();
            } catch (InterruptedException | ExecutionException exception) {
                Thread.currentThread().interrupt();
                System.err.println(exception.getMessage());
            }
        }).start());
        saveButton.setOnAction(e -> {
            FileChooser fileChooser = new FileChooser();
            fileChooser.setTitle("Save Process File");

            fileChooser.getExtensionFilters().add(
                    new FileChooser.ExtensionFilter("JSON Files", "*.json")
            );

            File file = fileChooser.showSaveDialog(root.getScene().getWindow());

            if (file != null) {
                this.mainViewController.saveProcessesToFile(file.toPath());
            }
        });
        loadButton.setOnAction(e -> {
                    FileChooser fileChooser = new FileChooser();
                    fileChooser.setTitle("Open Process File");

                    fileChooser.getExtensionFilters().add(
                            new FileChooser.ExtensionFilter("JSON Files", "*.json")
                    );

                    File file = fileChooser.showOpenDialog(root.getScene().getWindow());
                    new Thread(() -> {
                        try {
                            if (file != null) {
                                this.mainViewController.loadProcessesFromFile(file.toPath());
                            }
                        } catch (ExecutionException executionException) {
                            System.err.println(executionException.getMessage());
                        } catch (InterruptedException interruptedException) {
                            Thread.currentThread().interrupt();
                            System.err.println(interruptedException.getMessage());
                        }
                    }).start();
                });
        root.setTop(toolBar);
    }

    private VBox buildLeftSide() {
        VBox left = new VBox(10);

        Label title = new Label("Active Processes");

        pidColumn.setPrefWidth(90);
        nameColumn.setPrefWidth(220);
        aliasColumn.setPrefWidth(180);
        categoryColumn.setPrefWidth(120);
        cpuColumn.setPrefWidth(90);
        ramColumn.setPrefWidth(110);
        trackedTimeColumn.setPrefWidth(140);
        frozenColumn.setPrefWidth(90);

        processTable.getColumns().addAll(List.of(
                pidColumn,
                nameColumn,
                aliasColumn,
                categoryColumn,
                cpuColumn,
                ramColumn,
                trackedTimeColumn,
                frozenColumn
                )
        );

        processTable.setEditable(true);
        processTable.setRowFactory(tv -> {
            TableRow<ProcessEntry> row = new TableRow<>();
            row.setOnMouseClicked(event -> {
                if (!row.isEmpty() && event.getButton() == MouseButton.PRIMARY && event.getClickCount() == 2) {
                    ProcessEntry processEntry = row.getItem();
                    Stage stage = (Stage) root.getScene().getWindow();

                    refreshTimeLine.stop();
                    openProcessDetail(processEntry, stage);
                }
            });
            return row;
        });

        VBox.setVgrow(processTable, Priority.ALWAYS);
        left.getChildren().addAll(title, processTable);

        return left;
    }

    private void openProcessDetail(ProcessEntry processEntry, Stage stage) {
        Parent previousRoot = stage.getScene().getRoot();

        ProcessDetailController processDetailController =
                new ProcessDetailController(mainViewController.processService());

        String processName = processEntry.getOriginalName();
        long startTime = processEntry.getStartTime();

        int processRank = processDetailController.getProcessRank(processName, startTime);

        ProcessDetailView processDetailView =
                new ProcessDetailView(
                        processDetailController,
                        processName,
                        startTime,
                        processRank
                );

        processDetailView.setOnBack(() -> {
            stage.getScene().setRoot(previousRoot);
            refreshTimeLine.play();
        });

        stage.getScene().setRoot(processDetailView.getRoot());
    }

    private VBox buildRightSide() {
        VBox right = new VBox(16);
        right.setPrefWidth(420);
        right.setFillWidth(true);

        Label chartTitle = new Label("Time Distribution");

        categoryPieChart.setAnimated(true);
        categoryPieChart.setLabelsVisible(false);
        categoryPieChart.setLegendSide(Side.BOTTOM);
        categoryPieChart.setPrefSize(600, 600);
        categoryPieChart.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);

        VBox.setVgrow(categoryPieChart, Priority.ALWAYS);

        VBox summaryBox = buildSummaryBox();

        right.getChildren().addAll(chartTitle, categoryPieChart, summaryBox);
        return right;
    }

    private VBox buildSummaryBox() {
        Label summaryTitle = new Label("Category Summary");

        summaryBox.getChildren().add(summaryTitle);

        return summaryBox;
    }

    private HBox createCategoryRow(String categoryName, Label timeLabel, Button detailsButton) {
        VBox textBox = new VBox(4);
        Label nameLabel = new Label(categoryName);
        textBox.getChildren().addAll(nameLabel, timeLabel);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        return new HBox(10, textBox, spacer, detailsButton);
    }

    private void buildCenter() {
        HBox mainContent = new HBox(16);
        mainContent.setPadding(new Insets(16));

        VBox leftSide = buildLeftSide();
        VBox rightSide = buildRightSide();

        HBox.setHgrow(leftSide, Priority.ALWAYS);
        HBox.setHgrow(rightSide, Priority.ALWAYS);

        leftSide.setMaxWidth(Double.MAX_VALUE);
        rightSide.setMaxWidth(Double.MAX_VALUE);

        mainContent.getChildren().addAll(leftSide, rightSide);
        root.setCenter(mainContent);
    }

    private void configureAliasColumn() {
        aliasColumn.setCellFactory(TextFieldTableCell.forTableColumn());
        aliasColumn.setCellValueFactory(cellData ->
                new SimpleStringProperty(cellData.getValue().getAliasName()));
        aliasColumn.setOnEditStart(event -> refreshTimeLine.stop());
        aliasColumn.setOnEditCommit(event -> {
            ProcessEntry processEntry = event.getRowValue();
            String aliasName = event.getNewValue();
            mainViewController.updateProcessAliasName(processEntry, aliasName);
            processTable.refresh();
            refreshTimeLine.play();
        });
        aliasColumn.setOnEditCancel(event -> {
            processTable.refresh();
            refreshTimeLine.play();
        });
    }

    private void configureCategoryColumn() {
        categoryColumn.setCellFactory(TextFieldTableCell.forTableColumn());
        categoryColumn.setCellValueFactory(cellData ->
                new SimpleStringProperty(cellData.getValue().getCategory()));
        categoryColumn.setOnEditStart(event -> refreshTimeLine.stop());
        categoryColumn.setOnEditCommit(event -> {
            ProcessEntry processEntry = event.getRowValue();
            String category = event.getNewValue();
            mainViewController.updateProcessCategory(processEntry, category);
            processTable.refresh();
            refreshTimeLine.play();
        });
        categoryColumn.setOnEditCancel(event -> {
            processTable.refresh();
            refreshTimeLine.play();
        });
    }

    private void configureProcessTable() {
        pidColumn.setCellValueFactory(cellData ->
                new SimpleLongProperty(cellData.getValue().getProcessId()).asObject());

        nameColumn.setCellValueFactory(cellData ->
                new SimpleStringProperty(cellData.getValue().getOriginalName()));

        configureAliasColumn();

        configureCategoryColumn();

        cpuColumn.setCellValueFactory(cellData ->
                new SimpleDoubleProperty(cellData.getValue().getCpuUsage()).asObject());

        ramColumn.setCellValueFactory(cellData ->
                new SimpleDoubleProperty(cellData.getValue().getMemoryUsage()).asObject());

        trackedTimeColumn.setCellValueFactory(cellData ->
                new SimpleLongProperty(cellData.getValue().getTrackedTimeSeconds()).asObject());

        frozenColumn.setCellValueFactory(cellData ->
                new SimpleBooleanProperty(cellData.getValue().getTrackingFrozen()).asObject());

        cpuColumn.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(Double item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                }
                else {
                    setText(String.format("%.2f", item));
                }
            }
        });

        ramColumn.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(Double item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(formatSize(item));
                }
            }
        });

        trackedTimeColumn.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(Long item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                }
                else {
                    setText(formatSeconds(item));
                }
            }
        });

        processTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
    }

    private void addSummaryRow(String categoryName, long trackedTimeSeconds) {
        Label timeLabel = new Label(formatSeconds(trackedTimeSeconds));
        Button detailsButton = new Button("Details");
        openCategoryView(detailsButton, categoryName);

        HBox row = createCategoryRow(categoryName, timeLabel, detailsButton);

        timeLabels.put(categoryName, timeLabel);
        summaryRows.put(categoryName, row);
        summaryBox.getChildren().add(row);
    }

    private void updateSummaryRow(String categoryName, long trackedTimeSeconds) {
        Label timeLabel = timeLabels.get(categoryName);
        if (timeLabel != null) {
            timeLabel.setText(formatSeconds(trackedTimeSeconds));
        }
        else {
            addSummaryRow(categoryName, trackedTimeSeconds);
        }
    }

    private void fillPieChart() {
        Map<String, Long> categories = mainViewController.getCategoryTimes();

        pieChartData.clear();
        categoryPieChart.getData().clear();

        for (Map.Entry<String, Long> entry : categories.entrySet()) {
            String category = entry.getKey();
            long value = entry.getValue();

            PieChart.Data data = new PieChart.Data(category, value);
            pieChartData.put(category, data);
            categoryPieChart.getData().add(data);

            addSummaryRow(category, value);
        }
    }

    private void updatePieChart() {
        Map<String, Long> categories = mainViewController.getCategoryTimes();

        for (Map.Entry<String, Long> entry : categories.entrySet()) {
            String category = entry.getKey();
            long value = entry.getValue();

            PieChart.Data data = pieChartData.get(category);
            if (data != null) {
                data.setPieValue(value);
                updateSummaryRow(category, value);
            }
            else {
                PieChart.Data newData = new PieChart.Data(category, value);
                pieChartData.put(category, newData);
                categoryPieChart.getData().add(newData);
            }
        }

        Iterator<String> iterator = pieChartData.keySet().iterator();

        while (iterator.hasNext()) {
            String category = iterator.next();

            if (!categories.containsKey(category)) {
                PieChart.Data data = pieChartData.get(category);
                categoryPieChart.getData().remove(data);

                HBox row = summaryRows.get(category);
                if (row != null) {
                    summaryBox.getChildren().remove(row);
                }

                timeLabels.remove(category);
                summaryRows.remove(category);

                iterator.remove();
            }
        }
    }

    private void openCategoryView(Button detailsButton, String categoryName) {
        detailsButton.setOnAction(e -> {
            Stage stage = (Stage) root.getScene().getWindow();
            Parent previousRoot = stage.getScene().getRoot();

            CategoryViewController categoryViewController = new CategoryViewController(mainViewController.processService());
            CategoryView categoryView = new CategoryView(categoryViewController, categoryName);

            categoryView.setOnBack(() -> {
                stage.getScene().setRoot(previousRoot);
                refreshTimeLine.play();
            });

            stage.getScene().setRoot(categoryView.getRoot());
        });
    }

    private void refreshData() {
        updatePieChart();
        baseList.setAll(mainViewController.getProcesses());
    }

    public Parent getRoot() {
        return root;
    }
}