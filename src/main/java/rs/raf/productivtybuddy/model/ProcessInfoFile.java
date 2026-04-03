package rs.raf.productivtybuddy.model;

import java.util.ArrayList;
import java.util.List;

public class ProcessInfoFile {
    private List<ProcessInfoEntry> processes = new ArrayList<>();

    public List<ProcessInfoEntry> getProcesses() {
        return processes;
    }

    public void setProcesses(List<ProcessInfoEntry> processes) {
        this.processes = processes;
    }
}