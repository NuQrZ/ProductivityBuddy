package rs.raf.productivtybuddy.model;

public class ProcessInfoEntry {
    private String originalName;
    private String aliasName;
    private String category;
    private boolean isTrackingFrozen;
    private long totalTimeSeconds;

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

    public boolean getTrackingFrozen() {
        return isTrackingFrozen;
    }

    public void setTrackingFrozen(boolean trackingFrozen) {
        isTrackingFrozen = trackingFrozen;
    }

    public long getTotalTimeSeconds() {
        return totalTimeSeconds;
    }

    public void setTotalTimeSeconds(long totalTimeSeconds) {
        this.totalTimeSeconds = totalTimeSeconds;
    }
}