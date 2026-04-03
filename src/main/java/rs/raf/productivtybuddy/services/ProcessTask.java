package rs.raf.productivtybuddy.services;

import oshi.software.os.OSProcess;
import rs.raf.productivtybuddy.model.ProcessEntry;
import rs.raf.productivtybuddy.model.ProcessInfoEntry;
import rs.raf.productivtybuddy.model.ProcessKey;

import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.RecursiveTask;

public class ProcessTask extends RecursiveTask<Void> {
    private final int start;
    private final int end;
    private final List<OSProcess> processes;
    private final ConcurrentHashMap<ProcessKey, ProcessEntry> runtimeProcessMap;
    private final ConcurrentHashMap<String, ProcessInfoEntry> persistentProcessMap;
    private final long getProcessesTimeStamp;

    public ProcessTask(int start,
                       int end,
                       List<OSProcess> processes,
                       ConcurrentHashMap<ProcessKey, ProcessEntry> runtimeProcessMap,
                       ConcurrentHashMap<String, ProcessInfoEntry> persistentProcessMap,
                       long getProcessesTimeStamp) {
        this.start = start;
        this.end = end;
        this.processes = processes;
        this.runtimeProcessMap = runtimeProcessMap;
        this.persistentProcessMap = persistentProcessMap;
        this.getProcessesTimeStamp = getProcessesTimeStamp;
    }

    private void enumerateProcesses() {
        for (int i = start; i < end; i++) {
            try {
                OSProcess process = processes.get(i);

                String processName = process.getName();
                if (processName == null || processName.isBlank()) {
                    processName = "N/A";
                }

                long startTime = process.getStartTime();
                ProcessKey processKey = new ProcessKey(processName, startTime);

                long pid = process.getProcessID();
                double cpuUsage = process.getProcessCpuLoadCumulative();
                double memoryUsage = process.getResidentSetSize();
                String filePath = process.getPath();
                if (filePath == null || filePath.isBlank()) {
                    filePath = "N/A";
                }

                ProcessInfoEntry processInfoEntry = persistentProcessMap.get(processName);
                if (processInfoEntry == null) {
                    processInfoEntry = new ProcessInfoEntry();
                    processInfoEntry.setOriginalName(processName);
                    processInfoEntry.setAliasName(processName);
                    processInfoEntry.setCategory("Uncategorized");
                    processInfoEntry.setTotalTimeSeconds(0L);
                    processInfoEntry.setTrackingFrozen(false);

                    persistentProcessMap.putIfAbsent(processName, processInfoEntry);
                }

                ProcessEntry processEntry = runtimeProcessMap.get(processKey);
                if (processEntry == null) {
                    processEntry = new ProcessEntry();
                    processEntry.setAliasName(processInfoEntry.getAliasName());
                    processEntry.setCategory(processInfoEntry.getCategory());
                    processEntry.setTrackedTimeSeconds(processInfoEntry.getTotalTimeSeconds());
                    processEntry.setTrackingFrozen(processInfoEntry.getTrackingFrozen());
                    processEntry.setLastSeenAt(getProcessesTimeStamp);
                } else {
                    long differenceMillis = getProcessesTimeStamp - processEntry.getLastSeenAt();
                    long differenceSeconds = Math.max(0, differenceMillis / 1000);

                    if (!processEntry.getTrackingFrozen()) {
                        processEntry.setTrackedTimeSeconds(
                                processEntry.getTrackedTimeSeconds() + differenceSeconds
                        );
                    }

                    processEntry.setLastSeenAt(getProcessesTimeStamp);
                }

                processEntry.setProcessId(pid);
                processEntry.setOriginalName(processName);
                processEntry.setCpuUsage(cpuUsage);
                processEntry.setMemoryUsage(memoryUsage);
                processEntry.setStartTime(startTime);
                processEntry.setFilePath(filePath);

                runtimeProcessMap.put(processKey, processEntry);
            } catch (Exception exception) {
                System.err.println(exception.getMessage());
            }
        }
    }

    @Override
    protected Void compute() {
        int LIMIT = 20;
        if (end - start <= LIMIT) {
            enumerateProcesses();
            return null;
        }

        int mid = (start + end) / 2;

        ProcessTask leftTask = new ProcessTask(start, mid, processes, runtimeProcessMap, persistentProcessMap, getProcessesTimeStamp);
        ProcessTask rightTask = new ProcessTask(mid, end, processes, runtimeProcessMap, persistentProcessMap, getProcessesTimeStamp);

        invokeAll(leftTask, rightTask);
        return null;
    }
}
