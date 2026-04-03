package rs.raf.productivtybuddy.model;

public class ProcessEntry {
    private long processId;
    private String originalName;
    private String aliasName;
    private String category;

    private double cpuUsage;
    private double memoryUsage;

    private long trackedTimeSeconds;

    private boolean trackingFrozen;

    private long startTime;
    private long lastSeenAt;
    private String filePath;

    public long getProcessId() {
        return processId;
    }

    public void setProcessId(long processId) {
        this.processId = processId;
    }

    public String getOriginalName() {
        return originalName;
    }

    public void setOriginalName(String originalName) {
        this.originalName = originalName;
    }

    public String getAliasName() {
        return aliasName;
    }

    public void setAliasName(String aliasName) {
        this.aliasName = aliasName;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public double getCpuUsage() {
        return cpuUsage;
    }

    public void setCpuUsage(double cpuUsage) {
        this.cpuUsage = cpuUsage;
    }

    public double getMemoryUsage() {
        return memoryUsage;
    }

    public void setMemoryUsage(double memoryUsage) {
        this.memoryUsage = memoryUsage;
    }

    public long getTrackedTimeSeconds() {
        return trackedTimeSeconds;
    }

    public void setTrackedTimeSeconds(long trackedTimeSeconds) {
        this.trackedTimeSeconds = trackedTimeSeconds;
    }

    public boolean getTrackingFrozen() {
        return trackingFrozen;
    }

    public void setTrackingFrozen(boolean trackingFrozen) {
        this.trackingFrozen = trackingFrozen;
    }

    public long getStartTime() {
        return startTime;
    }

    public void setStartTime(long startTime) {
        this.startTime = startTime;
    }

    public long getLastSeenAt() {
        return lastSeenAt;
    }

    public void setLastSeenAt(long lastSeenAt) {
        this.lastSeenAt = lastSeenAt;
    }

    public String getFilePath() {
        return filePath;
    }

    public void setFilePath(String filePath) {
        this.filePath = filePath;
    }
}
