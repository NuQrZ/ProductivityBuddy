package rs.raf.productivtybuddy.controller;

import javafx.collections.ObservableList;
import rs.raf.productivtybuddy.model.ProcessEntry;
import rs.raf.productivtybuddy.services.ProcessService;

public class CategoryViewController {
    private final ProcessService processService;

    public CategoryViewController(ProcessService processService) {
        this.processService = processService;
    }

    public ObservableList<ProcessEntry> getProcessesByCategory(String category) {
        return processService.getProcessesByCategory(category);
    }
}
