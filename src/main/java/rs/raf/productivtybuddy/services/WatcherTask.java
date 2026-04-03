package rs.raf.productivtybuddy.services;

import rs.raf.productivtybuddy.utilities.Config;

import java.io.IOException;
import java.nio.file.*;

public class WatcherTask implements Runnable {
    private final ProcessService processService;
    private final Path path;

    public WatcherTask(ProcessService processService, Config config) {
        this.processService = processService;
        path = Path.of(config.getMappingFile()).toAbsolutePath();
    }

    @Override
    public void run() {
        try (WatchService watchService = FileSystems.getDefault().newWatchService()) {
            path.getParent().register(
                    watchService,
                    StandardWatchEventKinds.ENTRY_MODIFY,
                    StandardWatchEventKinds.ENTRY_CREATE
            );

            System.out.println("Watching: " + path);

            while (!Thread.currentThread().isInterrupted()) {
                WatchKey watchKey = watchService.take();

                for (WatchEvent<?> event : watchKey.pollEvents()) {
                    Path changedFilePath = (Path) event.context();

                    if (changedFilePath != null && changedFilePath.equals(path.getFileName())) {
                        System.out.println("File: \"process_info.json\" changed!");
                        processService.reloadProcessInfo();
                    }
                }

                boolean valid = watchKey.reset();
                if (!valid) {
                    break;
                }
            }
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            System.err.println("Watcher interrupted.");
        } catch (IOException exception) {
            System.err.println(exception.getMessage());
        }
    }
}