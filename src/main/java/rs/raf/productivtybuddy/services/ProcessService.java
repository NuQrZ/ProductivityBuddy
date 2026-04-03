package rs.raf.productivtybuddy.services;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import oshi.SystemInfo;
import oshi.software.os.OSProcess;
import oshi.software.os.OperatingSystem;
import rs.raf.productivtybuddy.model.ProcessEntry;
import rs.raf.productivtybuddy.model.ProcessInfoEntry;
import rs.raf.productivtybuddy.model.ProcessKey;
import rs.raf.productivtybuddy.utilities.Config;
import rs.raf.productivtybuddy.utilities.ProcessRegistry;

import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalTime;
import java.util.*;
import java.util.concurrent.*;

public class ProcessService {
    private final ProcessRegistry processRegistry;
    private final ForkJoinPool forkJoinPool = new ForkJoinPool();
    private final SystemInfo systemInfo = new SystemInfo();
    private final OperatingSystem operatingSystem = systemInfo.getOperatingSystem();
    private final FileService fileService;
    private final SnapshotService snapshotService;
    private final ExecutorService executorService = Executors.newSingleThreadExecutor();
    private final ScheduledExecutorService scheduledExecutorService = Executors.newSingleThreadScheduledExecutor();
    private volatile boolean shutDownCalled = false;

    private Thread processScanThread;
    private Thread analyticsThread;
    private Thread watcherThread;

    private final Config config;

    private LocalTime lastTriggeredFixedTime;

    public ProcessService(ProcessRegistry processRegistry, Config config) {
        this.processRegistry = processRegistry;
        this.fileService = new FileService(config);
        this.snapshotService = new SnapshotService();
        this.config = config;
    }

    private void stopThreads() throws InterruptedException {
        if (processScanThread != null) {
            processScanThread.interrupt();
            processScanThread.join();
            processScanThread = null;
        }

        if (analyticsThread != null) {
            analyticsThread.interrupt();
            analyticsThread.join();
            analyticsThread = null;
        }
    }

    private void stopWatcherThread() throws InterruptedException {
        if (watcherThread != null) {
            watcherThread.interrupt();
            watcherThread.join();
            watcherThread = null;
        }
    }

    private void startThreads() {
        startScanning();
        startAnalyzing();
    }

    private void removeOutdatedProcesses(long currentGetProcessesTimeStamp) {
        processRegistry.getRuntimeProcessesMap().entrySet().removeIf(
                entry -> entry.getValue().getLastSeenAt() != currentGetProcessesTimeStamp
        );
    }

    private void applyLoadedProcessesInfo(List<ProcessInfoEntry> loadedEntries) {
        if (loadedEntries == null || loadedEntries.isEmpty()) {
            return;
        }

        Map<String, ProcessInfoEntry> persistentMap = this.processRegistry.getPersistentProcessesMap();

        persistentMap.clear();

        for (ProcessInfoEntry processInfoEntry : loadedEntries) {
            if (processInfoEntry == null) {
                continue;
            }

            String originalName = processInfoEntry.getOriginalName();

            if (originalName == null || originalName.isBlank()) {
                continue;
            }

            persistentMap.put(originalName, processInfoEntry);
        }

        for (ProcessEntry runtimeEntry : this.processRegistry.getRuntimeProcessesMap().values()) {
            String originalName = runtimeEntry.getOriginalName();
            if (originalName == null || originalName.isBlank()) {
                continue;
            }

            ProcessInfoEntry persistentEntry = persistentMap.get(originalName);

            if (persistentEntry != null) {
                runtimeEntry.setAliasName(persistentEntry.getAliasName());
                runtimeEntry.setCategory(persistentEntry.getCategory());
                runtimeEntry.setTrackingFrozen(persistentEntry.getTrackingFrozen());
                runtimeEntry.setTrackedTimeSeconds(persistentEntry.getTotalTimeSeconds());
            }
        }
    }

    private void syncPersistentProcesses() {
        for (ProcessEntry processEntry : this.processRegistry.getRuntimeProcesses()) {
            String originalName = processEntry.getOriginalName();

            this.processRegistry.getPersistentProcessesMap().computeIfPresent(originalName, (key, value) -> {
                value.setTotalTimeSeconds(processEntry.getTrackedTimeSeconds());
                return value;
            });
        }
    }

    public void scanProcesses() {
        long now = System.currentTimeMillis();

        List<OSProcess> processes = operatingSystem.getProcesses();

        ProcessTask processTask = new ProcessTask(
                0,
                processes.size(),
                processes,
                processRegistry.getRuntimeProcessesMap(),
                processRegistry.getPersistentProcessesMap(),
                now
        );

        forkJoinPool.invoke(processTask);
        removeOutdatedProcesses(now);
    }

    public void analyzeProcesses() {
        Map<String, Long> categoryTimes = new HashMap<>();
        Map<String, List<ProcessEntry>> categoryProcesses = new HashMap<>();

        for (ProcessEntry processEntry : processRegistry.getRuntimeProcesses()) {
            String category = processEntry.getCategory();

            if (!categoryProcesses.containsKey(category)) {
                categoryProcesses.put(category, new ArrayList<>());
            }
            categoryProcesses.get(category).add(processEntry);

            if (!categoryTimes.containsKey(category)) {
                categoryTimes.put(category, 0L);
            }

            long currentTrackedTime = categoryTimes.get(category);
            currentTrackedTime += processEntry.getTrackedTimeSeconds();
            categoryTimes.put(category, currentTrackedTime);
        }

        processRegistry.setCategoryTimes(categoryTimes);
        processRegistry.setCategoryProcesses(categoryProcesses);
    }

    public void startScanning() {
        if (processScanThread == null || !processScanThread.isAlive()) {
            processScanThread = new Thread(new ProcessScanRunnable(this, this.config.getMonitorInterval()), "process-scan-thread");
            processScanThread.setDaemon(true);
            processScanThread.start();
        }
    }

    public void startAnalyzing() {
        if (analyticsThread == null || !analyticsThread.isAlive()) {
            analyticsThread = new Thread(new AnalysisRunnable(this, this.config.getMonitorInterval()), "analytics-thread");
            analyticsThread.setDaemon(true);
            analyticsThread.start();
        }
    }

    public void startWatching() {
        if (watcherThread == null || !watcherThread.isAlive()) {
            watcherThread = new Thread(new WatcherTask(this, config), "watcher-thread");
            watcherThread.setDaemon(true);
            watcherThread.start();
        }
    }

    public int getProcessRank(String processName, long startTime) {
        ProcessEntry target = getProcess(processName, startTime);

        if (target == null) {
            return -1;
        }

        List<ProcessEntry> processEntries = new ArrayList<>(this.processRegistry.getRuntimeProcesses());
        processEntries.sort(Comparator.comparingDouble(ProcessEntry::getMemoryUsage).reversed());

        for (int i = 0; i < processEntries.size(); i++) {
            ProcessEntry currentProcessEntry = processEntries.get(i);

            if (currentProcessEntry.getOriginalName().equals(processName) && currentProcessEntry.getStartTime() == startTime) {
                return i + 1;
            }
        }

        return -1;
    }

    public void updateProcessAliasName(ProcessEntry processEntry, String aliasName) {
        if (processEntry == null) {
            return;
        }

        String originalName = processEntry.getOriginalName();
        ProcessKey processKey = new ProcessKey(
                originalName,
                processEntry.getStartTime()
        );

        processRegistry.getRuntimeProcessesMap().computeIfPresent(processKey, (key, value) -> {
            value.setAliasName(aliasName);
            return value;
        });

        processRegistry.getPersistentProcessesMap().computeIfPresent(originalName, (key, value) -> {
            value.setAliasName(aliasName);
            return value;
        });
    }

    public void updateProcessCategory(ProcessEntry processEntry, String category) {
        if (processEntry == null) {
            return;
        }

        String originalName = processEntry.getOriginalName();
        ProcessKey processKey = new ProcessKey(
                originalName,
                processEntry.getStartTime()
        );

        processRegistry.getRuntimeProcessesMap().computeIfPresent(processKey, (key, value) -> {
            value.setCategory(category);
            return value;
        });

        processRegistry.getPersistentProcessesMap().computeIfPresent(originalName, (key, value) -> {
            value.setCategory(category);
            return value;
        });
    }

    public void updateFrozenFlag(String processName, long startTime, boolean isTrackingFrozen) {
        ProcessKey processKey = new ProcessKey(processName, startTime);

        processRegistry.getRuntimeProcessesMap().computeIfPresent(processKey, (key, value) -> {
            value.setTrackingFrozen(isTrackingFrozen);
            return value;
        });

        processRegistry.getPersistentProcessesMap().computeIfPresent(processName, (key, value) -> {
            value.setTrackingFrozen(isTrackingFrozen);
            return value;
        });
    }

    public List<ProcessEntry> getProcesses() {
        return processRegistry.getRuntimeProcesses();
    }

    public ProcessEntry getProcess(String processName, long startTime) {
        ProcessKey processKey = new ProcessKey(processName, startTime);
        return processRegistry.getRuntimeProcessesMap().get(processKey);
    }

    public ObservableList<ProcessEntry> getProcessesByCategory(String categoryName) {
        List<ProcessEntry> processEntries =
                processRegistry.getCategoryProcesses().getOrDefault(categoryName, List.of());

        return FXCollections.observableArrayList(processEntries);
    }

    public Map<String, Long> getCategoryTimes() {
        return processRegistry.getCategoryTimes();
    }

    public ObservableList<String> getDistinctCategories() {
        Set<String> distinctCategories = new HashSet<>();
        for (Map.Entry<String, Long> entry : processRegistry.getCategoryTimes().entrySet()) {
            distinctCategories.add(entry.getKey());
        }

        return FXCollections.observableArrayList(distinctCategories);
    }

    public Future<?> saveProcessesToInternalJson() {
        syncPersistentProcesses();
        List<ProcessInfoEntry> processInfoEntries = this.processRegistry.getPersistentProcesses();

        return executorService.submit(() -> {
            try {
                fileService.saveToJsonInternal(processInfoEntries);
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        });
    }

    public void loadProcessesFromInternalJson() throws InterruptedException {
        stopThreads();

        Future<List<ProcessInfoEntry>> futureTask =
                executorService.submit(fileService::loadFromJsonInternal);

        try {
            List<ProcessInfoEntry> loadedEntries = futureTask.get();
            applyLoadedProcessesInfo(loadedEntries);
        } catch (ExecutionException executionException) {
            throw new RuntimeException(executionException);
        } finally {
            startThreads();
        }
    }

    public void reloadProcessInfo() {
        executorService.submit(() -> {
            try {
                List<ProcessInfoEntry> processInfoEntries = fileService.loadFromJsonInternal();
                applyLoadedProcessesInfo(processInfoEntries);
            } catch (IOException ioException) {
                System.err.println(ioException.getMessage());
            }
        });
    }

    public void saveProcessesToFile(Path path) {
        syncPersistentProcesses();
        List<ProcessInfoEntry> processInfoEntries = this.processRegistry.getPersistentProcesses();

        executorService.submit(() -> {
            try {
                fileService.saveToFile(path, processInfoEntries);
            } catch (IOException ioException) {
                throw new RuntimeException(ioException);
            }
        });
    }

    public void loadProcessesFromFile(Path path)
            throws InterruptedException, ExecutionException {

        stopThreads();

        Future<List<ProcessInfoEntry>> futureTask =
                executorService.submit(() -> fileService.loadFromFile(path));

        try {
            List<ProcessInfoEntry> loadedEntries = futureTask.get();
            applyLoadedProcessesInfo(loadedEntries);
        } finally {
            startThreads();
        }
    }

    public void startSavingSnapshotsPeriodically() {
        scheduledExecutorService.scheduleWithFixedDelay(
                () -> executorService.submit(() -> {
                    try {
                        snapshotService.saveSnapShot(getProcesses());
                    } catch (IOException ioException) {
                        System.err.println(ioException.getMessage());
                    }
                }),
                config.getSnapshotInterval(),
                config.getSnapshotInterval(),
                TimeUnit.MILLISECONDS
        );
    }

    public void startFixedTimeSnapshots() {
        scheduledExecutorService.scheduleWithFixedDelay(() -> {
            LocalTime now = LocalTime.now().withNano(0);

            for (LocalTime fixedTime : config.getSnapshotFixedTimes()) {
                if (now.equals(fixedTime) && !now.equals(lastTriggeredFixedTime)) {
                    lastTriggeredFixedTime = now;

                    executorService.submit(() -> {
                        try {
                            snapshotService.saveSnapShot(getProcesses());
                        } catch (IOException e) {
                            System.err.println(e.getMessage());
                        }
                    });

                    break;
                }
            }

            if (!config.getSnapshotFixedTimes().contains(now)) {
                lastTriggeredFixedTime = null;
            }

        }, 1, 1, TimeUnit.SECONDS);
    }

    public synchronized void shutDown() throws InterruptedException, ExecutionException {
        if (shutDownCalled) {
            return;
        }
        shutDownCalled = true;

        stopThreads();
        stopWatcherThread();

        syncPersistentProcesses();

        Future<?> futureSaveProcessesInternal = saveProcessesToInternalJson();
        futureSaveProcessesInternal.get();

        forkJoinPool.shutdown();
        executorService.shutdown();
        scheduledExecutorService.shutdown();
    }
}