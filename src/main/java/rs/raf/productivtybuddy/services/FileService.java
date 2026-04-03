package rs.raf.productivtybuddy.services;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonSyntaxException;
import rs.raf.productivtybuddy.model.ProcessInfoEntry;
import rs.raf.productivtybuddy.model.ProcessInfoFile;
import rs.raf.productivtybuddy.utilities.Config;

import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class FileService {
    private final Config config;
    private final Gson gson = new GsonBuilder().setPrettyPrinting().create();

    public FileService(Config config) {
        this.config = config;
    }

    public void saveToJsonInternal(List<ProcessInfoEntry> entries) throws IOException {
        ProcessInfoFile file = new ProcessInfoFile();
        file.setProcesses(entries);

        System.out.println("Saving processes internally in progress...");
        try (FileWriter fileWriter = new FileWriter(config.getMappingFile())) {
            gson.toJson(file, fileWriter);
        }
        System.out.println("Current processes saved internally!");
    }

    public List<ProcessInfoEntry> loadFromJsonInternal() throws IOException, JsonSyntaxException {
        if (!Files.exists(Path.of(config.getMappingFile()))) {
            return new ArrayList<>();
        }

        try (FileReader fileReader = new FileReader(config.getMappingFile())) {
            ProcessInfoFile processInfoFile = gson.fromJson(fileReader, ProcessInfoFile.class);

            if (processInfoFile == null || processInfoFile.getProcesses() == null) {
                return new ArrayList<>();
            }

            return processInfoFile.getProcesses();
        }
    }

    public void saveToFile(Path path, List<ProcessInfoEntry> entries) throws IOException {
        ProcessInfoFile processInfoFile = new ProcessInfoFile();
        processInfoFile.setProcesses(entries);

        try(FileWriter fileWriter = new FileWriter(path.toFile())) {
            gson.toJson(processInfoFile, fileWriter);
        }

        System.out.println("File saved at " + path);
    }

    public List<ProcessInfoEntry> loadFromFile(Path path) throws IOException, JsonSyntaxException {
        if (!Files.exists(path)) {
            return new ArrayList<>();
        }

        try (FileReader fileReader = new FileReader(path.toFile())) {
            ProcessInfoFile processInfoFile = gson.fromJson(fileReader, ProcessInfoFile.class);

            if (processInfoFile == null || processInfoFile.getProcesses() == null) {
                return new ArrayList<>();
            }

            return processInfoFile.getProcesses();
        }
    }
}