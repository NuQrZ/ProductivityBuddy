package rs.raf.productivtybuddy.utilities;

import rs.raf.productivtybuddy.model.ProcessEntry;
import rs.raf.productivtybuddy.model.ProcessInfoEntry;
import rs.raf.productivtybuddy.model.ProcessKey;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class ProcessRegistry {
    private final ConcurrentHashMap<ProcessKey, ProcessEntry> runtimeProcesses = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, ProcessInfoEntry> persistentProcesses = new ConcurrentHashMap<>();
    private Map<String, Long> categoryTimes = new HashMap<>();
    private Map<String, List<ProcessEntry>> categoryProcesses = new HashMap<>();

    public ConcurrentHashMap<String, ProcessInfoEntry> getPersistentProcessesMap() {
        return persistentProcesses;
    }

    public List<ProcessInfoEntry> getPersistentProcesses() {
        return List.copyOf(persistentProcesses.values());
    }

    public ConcurrentHashMap<ProcessKey, ProcessEntry> getRuntimeProcessesMap() {
        return runtimeProcesses;
    }

    public List<ProcessEntry> getRuntimeProcesses() {
        return List.copyOf(runtimeProcesses.values());
    }

    public Map<String, Long> getCategoryTimes() {
        return categoryTimes;
    }

    public Map<String, List<ProcessEntry>> getCategoryProcesses() {
        return categoryProcesses;
    }

    public void setCategoryTimes(Map<String, Long> categoryTimes) {
        this.categoryTimes = categoryTimes;
    }

    public void setCategoryProcesses(Map<String, List<ProcessEntry>> categoryProcesses) {
        this.categoryProcesses = categoryProcesses;
    }
}
