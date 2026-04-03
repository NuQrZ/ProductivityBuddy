package rs.raf.productivtybuddy.utilities;

import java.io.InputStream;
import java.io.IOException;
import java.time.LocalTime;
import java.util.*;

public class Config {
    private final int monitorInterval;
    private final int snapshotInterval;
    private final String mappingFile;
    private final List<LocalTime> snapshotFixedTimes;

    public Config() {
        Properties properties = new Properties();

        try (InputStream input = getClass()
                .getClassLoader()
                .getResourceAsStream("config.properties")) {

            if (input == null) {
                throw new RuntimeException("config.properties not found");
            }

            properties.load(input);

        } catch (IOException e) {
            throw new RuntimeException("Failed to load config.properties", e);
        }

        this.monitorInterval = Integer.parseInt(
                properties.getProperty("monitor.interval", "1000")
        );

        this.snapshotInterval = Integer.parseInt(
                properties.getProperty("snapshot.interval", "1800000")
        );

        this.mappingFile = properties.getProperty(
                "mapping.file", "process_info.json"
        );

        this.snapshotFixedTimes = parseFixedTimes(properties);
    }

    private List<LocalTime> parseFixedTimes(Properties properties) {
        List<LocalTime> times = new ArrayList<>();

        for (String key : properties.stringPropertyNames()) {
            if (key.startsWith("snapshot.fixed_time_")) {
                String value = properties.getProperty(key);

                try {
                    times.add(LocalTime.parse(value));
                } catch (Exception e) {
                    System.err.println("Invalid time format in config: " + value);
                }
            }
        }

        times.sort(Comparator.naturalOrder());
        return times;
    }

    public int getMonitorInterval() {
        return monitorInterval;
    }

    public int getSnapshotInterval() {
        return snapshotInterval;
    }

    public String getMappingFile() {
        return mappingFile;
    }

    public List<LocalTime> getSnapshotFixedTimes() {
        return Collections.unmodifiableList(snapshotFixedTimes);
    }
}