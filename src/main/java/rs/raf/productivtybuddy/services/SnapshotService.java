package rs.raf.productivtybuddy.services;

import rs.raf.productivtybuddy.model.ProcessEntry;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

public class SnapshotService {

    public void saveSnapShot(List<ProcessEntry> processes) throws IOException {
        LocalDateTime now = LocalDateTime.now();

        String fileName = "snapshot_" +
                now.format(DateTimeFormatter.ofPattern("yyyy_MM_dd_HH_mm_ss")) +
                ".csv";

        Path path = Path.of(fileName);

        try (BufferedWriter writer = Files.newBufferedWriter(
                path,
                StandardOpenOption.CREATE,
                StandardOpenOption.TRUNCATE_EXISTING
        )) {
            writer.write("timestamp,pid,process_name,cpu_usage,ram_usage,category,alias_name");
            writer.newLine();

            for (ProcessEntry processEntry : processes) {
                writer.write(createRow(processEntry, now));
                writer.newLine();
            }
        }
    }

    private String createRow(ProcessEntry processEntry, LocalDateTime timestamp) {
        return String.format(
                Locale.US,
                "%s,%d,%s,%.6f,%.0f,%s,%s",
                timestamp.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")),
                processEntry.getProcessId(),
                escapeCsv(processEntry.getOriginalName()),
                processEntry.getCpuUsage(),
                processEntry.getMemoryUsage(),
                escapeCsv(processEntry.getCategory()),
                escapeCsv(processEntry.getAliasName())
        );
    }

    private String escapeCsv(String value) {
        if (value == null) {
            return "";
        }

        String escaped = value.replace("\"", "\"\"");

        if (escaped.contains(",") || escaped.contains("\"") || escaped.contains("\n")) {
            return "\"" + escaped + "\"";
        }

        return escaped;
    }
}