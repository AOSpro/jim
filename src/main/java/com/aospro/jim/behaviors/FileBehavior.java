package com.aospro.jim.behaviors;

import com.aospro.jim.buffer.TextBuffer;
import com.aospro.jim.io.FileIO;
import com.aospro.jim.io.JimConfig;

import java.io.IOException;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.Properties;

public final class FileBehavior {
    private FileBehavior() {
    }

    public record OpenResult(
            TextBuffer buffer,
            Properties filetypeSettings,
            String statusMessage) {
    }

    public record SaveResult(
            Path filePath,
            String statusMessage,
            boolean saved,
            boolean quit) {
    }

    public static OpenResult open(Path path, TextBuffer buffer, JimConfig config)
            throws IOException {
        Path normalizedPath = path.toAbsolutePath().normalize();
        boolean exists = java.nio.file.Files.exists(normalizedPath);
        if (!exists && !java.nio.file.Files.notExists(normalizedPath)) {
            throw new IOException("Cannot determine whether the path exists: " + normalizedPath);
        }
        if (exists && !java.nio.file.Files.isRegularFile(normalizedPath)) {
            throw new IOException("Not a regular file: " + normalizedPath);
        }

        String text = exists ? FileIO.readUtf8(normalizedPath) : "";
        Properties settings = config == null
                ? new Properties()
                : config.getFiletypeSettings(normalizedPath);
        buffer.setText(text);
        String fileName = normalizedPath.getFileName().toString();
        return new OpenResult(
                buffer,
                settings,
                exists ? "Opened " + fileName : "New file: " + fileName);
    }

    public static SaveResult save(
            Path currentPath,
            String argument,
            String text,
            boolean quitAfterSave,
            Path workingDirectory) {
        Path target = currentPath;
        if (!argument.isEmpty()) {
            try {
                Path requested = Path.of(argument);
                target = requested.isAbsolute() ? requested : workingDirectory.resolve(requested);
            } catch (InvalidPathException e) {
                return new SaveResult(currentPath, "Invalid file path: " + e.getInput(),
                        false, false);
            }
        }
        if (target == null) {
            return new SaveResult(null,
                    "No file name; start with a file path or use :w <path>",
                    false, false);
        }

        try {
            Path normalizedTarget = target.toAbsolutePath().normalize();
            FileIO.writeUtf8(normalizedTarget, text);
            return new SaveResult(
                    normalizedTarget,
                    "Wrote " + normalizedTarget.getFileName(),
                    true,
                    quitAfterSave);
        } catch (IOException e) {
            return new SaveResult(currentPath, "Write failed: " + e.getMessage(),
                    false, false);
        }
    }
}
