package rs.raf.productivtybuddy.utilities;

public class FormatUtility {
    public static String formatSeconds(long totalSeconds) {
        long hours = totalSeconds / 3600;
        long minutes = (totalSeconds % 3600) / 60;
        long seconds = totalSeconds % 60;
        return hours + "h " + minutes + "m " + seconds + "s";
    }

    public static String formatSize(double memoryUsage) {
        long[] sizes = {
                1024L * 1024 * 1024 * 1024,
                1024L * 1024 * 1024,
                1024L * 1024,
                1024L,
                1L
        };

        String[] units = {"TB", "GB", "MB", "KB", "B"};

        for (int i = 0; i < sizes.length; i++) {
            if (memoryUsage >= sizes[i]) {
                double result = memoryUsage / sizes[i];
                return String.format("%.2f %s", result, units[i]);
            }
        }

        return "0 B";
    }
}
