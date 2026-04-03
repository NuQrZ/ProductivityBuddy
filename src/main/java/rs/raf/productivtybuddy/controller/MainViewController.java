package rs.raf.productivtybuddy.controller;

import rs.raf.productivtybuddy.model.ProcessEntry;
import rs.raf.productivtybuddy.services.ProcessService;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;

public record MainViewController(ProcessService processService) {

    public List<ProcessEntry> getProcesses() {
        return this.processService.getProcesses();
    }

    public void updateProcessAliasName(ProcessEntry processEntry, String aliasName) {
        this.processService.updateProcessAliasName(processEntry, aliasName);
    }

    public void updateProcessCategory(ProcessEntry processEntry, String category) {
        this.processService.updateProcessCategory(processEntry, category);
    }

    public Map<String, Long> getCategoryTimes() {
        return this.processService.getCategoryTimes();
    }

    public void loadProcessesInternal() throws ExecutionException, InterruptedException {
        this.processService.loadProcessesFromInternalJson();
    }

    public void saveProcessesToFile(Path path) {
        this.processService.saveProcessesToFile(path);
    }

    public void loadProcessesFromFile(Path path) throws ExecutionException, InterruptedException {
        this.processService.loadProcessesFromFile(path);
    }

    public void shutDown() throws InterruptedException, ExecutionException {
        this.processService.shutDown();
    }
}