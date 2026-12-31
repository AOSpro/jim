package com.aospro.jim.io;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JimConfigTest {
    @Test
    void loadsDefaultsBeforeUserOverrides(@TempDir Path directory) throws IOException {
        Files.writeString(directory.resolve("config.jim"), "command_timeout_ms=350\n");

        JimConfig config = JimConfig.load(directory);

        assertEquals(350, config.getCommandTimeoutMillis());
        assertEquals(1000, config.getHistoryMaxSize());
        assertTrue(Files.isDirectory(directory.resolve("ft")));
    }

    @Test
    void loadsLowercaseLastExtensionSettingsAndIgnoresMissingOrExtensionlessFiles(
            @TempDir Path directory) throws IOException {
        JimConfig config = JimConfig.load(directory);
        Path ft = directory.resolve("ft");
        Files.writeString(ft.resolve("java.jim"), "indent=4\n");
        Files.writeString(ft.resolve("gz.jim"), "binary=true\n");

        assertEquals("4", config.getFiletypeSettings(Path.of("Sample.JAVA")).getProperty("indent"));
        assertEquals("true",
                config.getFiletypeSettings(Path.of("archive.tar.gz")).getProperty("binary"));
        assertTrue(config.getFiletypeSettings(Path.of("Makefile")).isEmpty());
        assertTrue(config.getFiletypeSettings(Path.of(".gitignore")).isEmpty());
        assertTrue(config.getFiletypeSettings(Path.of("unknown.zz")).isEmpty());
    }
}
