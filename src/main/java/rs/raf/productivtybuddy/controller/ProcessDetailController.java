package rs.raf.productivtybuddy.controller;

import javafx.collections.ObservableList;
import rs.raf.productivtybuddy.model.ProcessEntry;
import rs.raf.productivtybuddy.services.ProcessService;

public class ProcessDetailController {
    private final ProcessService processService;

    public ProcessDetailController(ProcessService processService) {
        this.processService = processService;
    }

    public void updateProcessAliasName(ProcessEntry processEntry, String aliasName) {
        this.processService.updateProcessAliasName(processEntry, aliasName);
    }

    public void updateProcessCategory(ProcessEntry processEntry, String category) {
        this.processService.updateProcessCategory(processEntry, category);
    }

    public void updateIsTrackingFrozen(String processName, long startTime, boolean isTrackingFrozen) {
        this.processService.updateFrozenFlag(processName, startTime, isTrackingFrozen);
    }

    public void killProcess(long processId) {
        try {
            ProcessHandle.of(processId).ifPresent(ProcessHandle::destroy);
        } catch (Exception exception) {
            System.err.println(exception.getMessage());
        }
    }

    public ProcessEntry getProcess(String processName, long startTime) {
        return this.processService.getProcess(processName, startTime);
    }

    public int getProcessRank(String processName, long startTime) {
        return this.processService.getProcessRank(processName, startTime);
    }

    public ObservableList<String> getDistinctCategories() {
        return this.processService.getDistinctCategories();
    }
}
