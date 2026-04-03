package rs.raf.productivtybuddy.services;

public class ProcessScanRunnable implements Runnable {
    private final ProcessService processService;
    private final int milliSeconds;

    public ProcessScanRunnable(ProcessService processService, int milliSeconds) {
        this.processService = processService;
        this.milliSeconds = milliSeconds;
    }

    @Override
    public void run() {
        while (!Thread.currentThread().isInterrupted()) {
            processService.scanProcesses();

            try {
                Thread.sleep(milliSeconds);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }
}
