package com.aospro.jim.io;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ClipboardRegistersTest {
    @Test
    void keepsLatestAndNinePreviousYanksAndPersistsOnlyNumberedRegisters(
            @TempDir Path directory) throws IOException {
        Path file = directory.resolve("clipboard.jim");
        MemoryClipboard system = new MemoryClipboard();
        ClipboardRegisters registers = new ClipboardRegisters(file, system);
        for (char value = 'a'; value <= 'l'; value++) {
            assertTrue(registers.setLatest(String.valueOf(value)));
        }

        assertEquals("l", registers.get("0"));
        assertEquals("k", registers.get("1"));
        assertEquals("c", registers.get("9"));
        assertEquals("l", registers.get("+"));

        String persisted = Files.readString(file);
        assertFalse(persisted.contains("+="));
        assertFalse(persisted.contains("private"));
        ClipboardRegisters loaded = new ClipboardRegisters(file, system);
        assertEquals("l", loaded.get("0"));
        assertEquals("c", loaded.get("9"));
    }

    @Test
    void systemRegisterIsNotWrittenToDisk(@TempDir Path directory) throws IOException {
        Path file = directory.resolve("clipboard.jim");
        MemoryClipboard system = new MemoryClipboard();
        ClipboardRegisters registers = new ClipboardRegisters(file, system);
        registers.setSystemClipboard("private system value");
        registers.persist();

        assertEquals("private system value", registers.get("+"));
        assertFalse(Files.readString(file).contains("private"));
        assertTrue(Files.readString(file).isEmpty());
    }

    private static final class MemoryClipboard implements ClipboardAccess {
        private String value = "";

        @Override
        public boolean write(String value) {
            this.value = value;
            return true;
        }

        @Override
        public Optional<String> read() {
            return Optional.of(value);
        }
    }
}
