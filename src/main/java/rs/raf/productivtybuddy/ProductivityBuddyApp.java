package rs.raf.productivtybuddy;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;
import rs.raf.productivtybuddy.controller.MainViewController;
import rs.raf.productivtybuddy.services.ProcessService;
import rs.raf.productivtybuddy.utilities.Config;
import rs.raf.productivtybuddy.utilities.ProcessRegistry;
import rs.raf.productivtybuddy.view.MainView;

import java.util.concurrent.ExecutionException;

public class ProductivityBuddyApp extends Application {
    private ProcessService processService;

    @Override
    public void start(Stage primaryStage) {
        Config config = new Config();

        Application.setUserAgentStylesheet(
                new atlantafx.base.theme.Dracula().getUserAgentStylesheet()
        );

        ProcessRegistry registry = new ProcessRegistry();
        this.processService = new ProcessService(registry, config);
        MainViewController mainViewController = new MainViewController(processService);

        try {
            mainViewController.loadProcessesInternal();
        } catch (ExecutionException | InterruptedException exception) {
            System.err.println(exception.getMessage());
        }

        processService.startWatching();
        processService.startSavingSnapshotsPeriodically();
        processService.startFixedTimeSnapshots();

        MainView mainView = new MainView(mainViewController);
        Scene scene = new Scene(mainView.getRoot(), 1280, 760);

        primaryStage.setTitle("Productivity Buddy");
        primaryStage.setScene(scene);

        primaryStage.setOnCloseRequest(event -> {
            try {
                processService.shutDown();
            } catch (Exception e) {
                System.err.println(e.getMessage());
            }
        });

        primaryStage.show();
    }

    @Override
    public void stop() throws Exception {
        if (processService != null) {
            processService.shutDown();
        }
        super.stop();
    }
}