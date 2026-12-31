package com.aospro.jim.io;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;

public final class CommandHistory {
    private final Path path;
    private final int maximumSize;
    private final List<String> entries = new ArrayList<>();

    public CommandHistory(Path path, int maximumSize) throws IOException {
        if (maximumSize < 1) {
            throw new IllegalArgumentException("maximumSize must be positive");
        }
        this.path = path;
        this.maximumSize = maximumSize;
        if (Files.exists(path)) {
            entries.addAll(Files.readAllLines(path, StandardCharsets.UTF_8));
            int loadedSize = entries.size();
            trim();
            if (entries.size() != loadedSize) {
                writeEntries();
            }
        }
    }

    public List<String> entries() {
        return List.copyOf(entries);
    }

    public void append(String command) throws IOException {
        // TODO: filter sensitive commands before writing history.
        entries.add(command);
        trim();
        writeEntries();
    }

    private void writeEntries() throws IOException {
        Files.write(path, entries, StandardCharsets.UTF_8,
                StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
    }

    private void trim() {
        if (entries.size() > maximumSize) {
            entries.subList(0, entries.size() - maximumSize).clear();
        }
    }
}
