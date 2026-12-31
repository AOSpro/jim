package com.aospro.jim.io;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CommandHistoryTest {
    @Test
    void appendsCommandsAndLoadsThemAcrossInstances(@TempDir Path directory) throws IOException {
        Path file = directory.resolve("history.jim");
        CommandHistory history = new CommandHistory(file, 2);
        history.append("help");
        history.append("search hello");
        history.append("w");

        CommandHistory loaded = new CommandHistory(file, 2);
        assertEquals(java.util.List.of("search hello", "w"), loaded.entries());
    }
}
