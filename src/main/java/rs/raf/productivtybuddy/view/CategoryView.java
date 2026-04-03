package rs.raf.productivtybuddy.view;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.property.SimpleLongProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.SortedList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.util.Duration;
import rs.raf.productivtybuddy.controller.CategoryViewController;
import rs.raf.productivtybuddy.model.ProcessEntry;

import java.util.Comparator;
import java.util.List;

import static rs.raf.productivtybuddy.utilities.FormatUtility.formatSeconds;
import static rs.raf.productivtybuddy.utilities.FormatUtility.formatSize;

public class CategoryView {
    private final BorderPane root = new BorderPane();

    private final Button backButton = new Button("← Back");

    private final TableView<ProcessEntry> categoryProcessTable = new TableView<>();

    private final TableColumn<ProcessEntry, Long> pidColumn = new TableColumn<>("PID");
    private final TableColumn<ProcessEntry, String> nameColumn = new TableColumn<>("Process Name");
    private final TableColumn<ProcessEntry, String> aliasColumn = new TableColumn<>("Alias");
    private final TableColumn<ProcessEntry, Double> cpuColumn = new TableColumn<>("CPU %");
    private final TableColumn<ProcessEntry, Double> ramColumn = new TableColumn<>("RAM");
    private final TableColumn<ProcessEntry, Long> trackedTimeColumn = new TableColumn<>("Tracked Time");
    private final TableColumn<ProcessEntry, Boolean> frozenColumn = new TableColumn<>("Frozen");

    private final CategoryAxis yAxis = new CategoryAxis();
    private final NumberAxis xAxis = new NumberAxis();
    private final BarChart<Number, String> topProcessesChart = new BarChart<>(xAxis, yAxis);

    private final XYChart.Series<Number, String> topProcessesSeries = new XYChart.Series<>();

    private final CategoryViewController categoryViewController;
    private final ObservableList<ProcessEntry> categoryProcesses = FXCollections.observableArrayList();
    private final String categoryName;

    private Timeline refreshTimeLine;
    private Runnable onBack;

    public CategoryView(CategoryViewController categoryViewController, String categoryName) {
        this.categoryViewController = categoryViewController;
        this.categoryName = categoryName;

        SortedList<ProcessEntry> sortedProcesses = new SortedList<>(categoryProcesses);
        sortedProcesses.comparatorProperty().bind(categoryProcessTable.comparatorProperty());

        buildTop();
        buildCenter();
        configureProcessTable();

        categoryProcessTable.setItems(sortedProcesses);

        backButton.setOnAction(event -> {
            if (onBack != null) {
                if (refreshTimeLine != null) {
                    refreshTimeLine.stop();
                }
                onBack.run();
            }
        });

        refreshData();

        buildChartData();

        refreshTimeLine = new Timeline(
                new KeyFrame(Duration.seconds(1), e -> refreshData())
        );
        refreshTimeLine.setCycleCount(Timeline.INDEFINITE);
        refreshTimeLine.play();
    }

    private void buildTop() {
        HBox topBar = new HBox(10, backButton, new Label("Process Details"));
        topBar.setAlignment(Pos.BASELINE_LEFT);
        topBar.setPadding(new Insets(12));
        root.setTop(topBar);
    }

    private void buildCenter() {
        HBox content = new HBox(16);
        content.setPadding(new Insets(16));

        VBox left = buildLeftSide();
        VBox right = buildRightSide();

        HBox.setHgrow(left, Priority.ALWAYS);

        content.getChildren().addAll(left, right);
        root.setCenter(content);
    }

    private VBox buildLeftSide() {
        VBox left = new VBox(10);

        Label title = new Label("Processes in Category");

        pidColumn.setPrefWidth(90);
        nameColumn.setPrefWidth(220);
        aliasColumn.setPrefWidth(180);
        cpuColumn.setPrefWidth(90);
        ramColumn.setPrefWidth(110);
        trackedTimeColumn.setPrefWidth(140);
        frozenColumn.setPrefWidth(90);

        categoryProcessTable.getColumns().addAll(List.of(
                pidColumn,
                nameColumn,
                aliasColumn,
                cpuColumn,
                ramColumn,
                trackedTimeColumn,
                frozenColumn
            )
        );

        VBox.setVgrow(categoryProcessTable, Priority.ALWAYS);
        left.getChildren().addAll(title, categoryProcessTable);

        return left;
    }

    private void configureProcessTable() {
        pidColumn.setCellValueFactory(cellData ->
                new SimpleLongProperty(cellData.getValue().getProcessId()).asObject());

        nameColumn.setCellValueFactory(cellData ->
                new SimpleStringProperty(cellData.getValue().getOriginalName()));

        aliasColumn.setCellValueFactory(cellData -> {
            String alias = cellData.getValue().getAliasName();
            return new SimpleStringProperty(alias == null ? "" : alias);
        });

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
                setText(empty || item == null ? null : String.format("%.2f", item));
            }
        });

        ramColumn.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(Double item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : formatSize(item));
            }
        });

        trackedTimeColumn.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(Long item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : formatSeconds(item));
            }
        });

        categoryProcessTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
    }

    private VBox buildRightSide() {
        VBox right = new VBox(10);
        right.setPrefWidth(430);

        Label title = new Label("Top 10 by Tracked Time");

        xAxis.setLabel("Process");
        yAxis.setLabel("Time (seconds)");

        topProcessesChart.setTitle("Top 10 Processes");
        topProcessesChart.setAnimated(false);
        topProcessesChart.setLegendVisible(false);

        topProcessesSeries.setName("Tracked Time");

        VBox.setVgrow(topProcessesChart, Priority.ALWAYS);
        right.getChildren().addAll(title, topProcessesChart);

        return right;
    }

    private void buildChartData() {
        topProcessesChart.getData().clear();
        List<ProcessEntry> topProcesses = categoryProcesses.stream()
                .sorted(Comparator.comparingLong(ProcessEntry::getTrackedTimeSeconds).reversed())
                .limit(10)
                .toList();

        topProcessesSeries.getData().clear();

        for (ProcessEntry processEntry : topProcesses) {
            String name = processEntry.getOriginalName() + " (" + processEntry.getProcessId() + ")";
            topProcessesSeries.getData().add(new XYChart.Data<>(processEntry.getTrackedTimeSeconds(), name));
        }
        topProcessesChart.getData().add(topProcessesSeries);
    }

    private void refreshData() {
        categoryProcesses.setAll(categoryViewController.getProcessesByCategory(categoryName));
        buildChartData();
        categoryProcessTable.refresh();
    }

    public Parent getRoot() {
        return root;
    }

    public void setOnBack(Runnable onBack) {
        this.onBack = onBack;
    }
}