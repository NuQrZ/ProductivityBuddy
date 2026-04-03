package rs.raf.productivtybuddy.services;

public class AnalysisRunnable implements Runnable {
    private final ProcessService processService;
    private final long milliSeconds;

    public AnalysisRunnable(ProcessService processService, int milliSeconds) {
        this.processService = processService;
        this.milliSeconds = milliSeconds;
    }

    @Override
    public void run() {
        while (!Thread.currentThread().isInterrupted()) {
            this.processService.analyzeProcesses();

            try {
                Thread.sleep(milliSeconds);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }
}
