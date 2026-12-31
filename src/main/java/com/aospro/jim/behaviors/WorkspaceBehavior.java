package com.aospro.jim.behaviors;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;

public final class WorkspaceBehavior {
    private WorkspaceBehavior() {
    }

    public record Result(Path workingDirectory, String statusMessage, List<String> output) {
    }

    public static Path resolve(Path workingDirectory, String value) {
        Path path = Path.of(value);
        return (path.isAbsolute() ? path : workingDirectory.resolve(path))
                .toAbsolutePath().normalize();
    }

    public static Result changeDirectory(Path currentDirectory, String argument) {
        try {
            Path target = argument.isBlank()
                    ? Path.of(System.getProperty("user.home")).toAbsolutePath().normalize()
                    : resolve(currentDirectory, argument);
            if (!Files.isDirectory(target)) {
                return new Result(currentDirectory, "Not a directory: " + target, List.of());
            }
            return new Result(target, "Changed directory to " + target, List.of());
        } catch (InvalidPathException e) {
            return new Result(currentDirectory, "Invalid directory path: " + e.getInput(), List.of());
        }
    }

    public static Result list(Path workingDirectory, String argument) {
        try {
            Path target = argument.isBlank()
                    ? workingDirectory
                    : resolve(workingDirectory, argument);
            if (!Files.isDirectory(target)) {
                return new Result(workingDirectory, "Not a directory: " + target, List.of());
            }
            try (var entries = Files.list(target)) {
                List<String> output = entries
                        .sorted(Comparator.comparing(path -> path.getFileName().toString()))
                        .map(path -> path.getFileName()
                                + (Files.isDirectory(path) ? "/" : ""))
                        .toList();
                if (output.isEmpty()) {
                    output = List.of("(empty)");
                }
                return new Result(workingDirectory, "Contents of " + target, output);
            }
        } catch (InvalidPathException e) {
            return new Result(workingDirectory, "Invalid path: " + e.getInput(), List.of());
        } catch (IOException e) {
            return new Result(workingDirectory, "List failed: " + e.getMessage(), List.of());
        }
    }

    public static Result makeDirectory(Path workingDirectory, String argument) {
        if (argument.isBlank()) {
            return new Result(workingDirectory, "Usage: :mkdir <directory>", List.of());
        }
        try {
            Path target = resolve(workingDirectory, argument);
            Files.createDirectories(target);
            return new Result(workingDirectory, "Created directory " + target, List.of());
        } catch (InvalidPathException e) {
            return new Result(workingDirectory, "Invalid path: " + e.getInput(), List.of());
        } catch (IOException e) {
            return new Result(workingDirectory, "Mkdir failed: " + e.getMessage(), List.of());
        }
    }

    public static Result removeFile(Path workingDirectory, String argument) {
        if (argument.isBlank()) {
            return new Result(workingDirectory, "Usage: :rm <file>", List.of());
        }
        try {
            Path target = resolve(workingDirectory, argument);
            if (Files.isDirectory(target)) {
                return new Result(workingDirectory, "Refusing to remove directory: " + target,
                        List.of());
            }
            if (!Files.deleteIfExists(target)) {
                return new Result(workingDirectory, "No such file: " + target, List.of());
            }
            return new Result(workingDirectory, "Removed " + target, List.of());
        } catch (InvalidPathException e) {
            return new Result(workingDirectory, "Invalid path: " + e.getInput(), List.of());
        } catch (IOException e) {
            return new Result(workingDirectory, "Remove failed: " + e.getMessage(), List.of());
        }
    }
}
