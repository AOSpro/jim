package com.aospro.jim.io;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Properties;

public final class JimConfig {
    private static final List<String> BUILTIN_FILETYPES =
            List.of("c", "cpp", "java", "html", "js", "css");
    private final Properties values;
    private final Path directory;

    private JimConfig(Path directory, Properties values) {
        this.directory = directory;
        this.values = values;
    }

    public static JimConfig load(Path directory) throws IOException {
        Path builtinDirectory = directory.resolve("defaults");
        Files.createDirectories(builtinDirectory.resolve("ft"));
        Files.createDirectories(directory.resolve("ft"));
        installBundledDefault("/defaults/config.jim", builtinDirectory.resolve("config.jim"));
        installBundledDefault("/defaults/help.jim", builtinDirectory.resolve("help.jim"));
        for (String filetype : BUILTIN_FILETYPES) {
            installBundledDefault(
                    "/defaults/ft/" + filetype + ".jim",
                    builtinDirectory.resolve("ft").resolve(filetype + ".jim"));
        }

        Properties merged = readProperties(builtinDirectory.resolve("config.jim"));
        Path overrides = directory.resolve("config.jim");
        if (Files.exists(overrides)) {
            merged.putAll(readProperties(overrides));
        }
        validatePositiveInteger(merged, "command_timeout_ms", 200);
        validatePositiveInteger(merged, "history_max_size", 1000);
        return new JimConfig(directory, merged);
    }

    public Path getDirectory() {
        return directory;
    }

    public int getCommandTimeoutMillis() {
        return Integer.parseInt(values.getProperty("command_timeout_ms", "200"));
    }

    public int getHistoryMaxSize() {
        return Integer.parseInt(values.getProperty("history_max_size", "1000"));
    }

    public String get(String key) {
        return values.getProperty(key);
    }

    public Properties getFiletypeSettings(Path file) throws IOException {
        Properties settings = new Properties();
        String extension = extensionOf(file);
        if (extension == null) {
            return settings;
        }
        Path builtinSettings = directory.resolve("defaults")
                .resolve("ft").resolve(extension + ".jim");
        if (Files.exists(builtinSettings)) {
            settings.putAll(readProperties(builtinSettings));
        }
        Path settingsFile = directory.resolve("ft").resolve(extension + ".jim");
        if (Files.exists(settingsFile)) {
            settings.putAll(readProperties(settingsFile));
        }
        return settings;
    }

    public static String extensionOf(Path file) {
        Path namePath = file.getFileName();
        if (namePath == null) {
            return null;
        }
        String name = namePath.toString();
        int dot = name.lastIndexOf('.');
        if (dot <= 0 || dot == name.length() - 1) {
            // TODO: Extensionless filetype matching is deferred; do not infer a fallback.
            return null;
        }
        return name.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    private static Properties readProperties(Path path) throws IOException {
        Properties properties = new Properties();
        try (var reader = Files.newBufferedReader(path)) {
            properties.load(reader);
        }
        return properties;
    }

    private static void installBundledDefault(String resourcePath, Path target)
            throws IOException {
        if (Files.exists(target)) {
            return;
        }
        try (InputStream resource = JimConfig.class.getResourceAsStream(resourcePath)) {
            if (resource == null) {
                throw new IOException("Missing bundled resource " + resourcePath);
            }
            Files.copy(resource, target);
        }
    }

    private static void validatePositiveInteger(Properties properties, String key, int fallback)
            throws IOException {
        String value = properties.getProperty(key, Integer.toString(fallback));
        try {
            if (Integer.parseInt(value) <= 0) {
                throw new NumberFormatException();
            }
        } catch (NumberFormatException e) {
            throw new IOException("Configuration " + key + " must be a positive integer", e);
        }
    }
}
