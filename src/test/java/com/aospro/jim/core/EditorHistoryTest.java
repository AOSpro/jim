package com.aospro.jim.core;

import com.googlecode.lanterna.input.KeyStroke;
import com.googlecode.lanterna.input.KeyType;
import com.aospro.jim.io.ClipboardRegisters;
import com.aospro.jim.io.CommandHistory;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;

class EditorHistoryTest {
    @Test
    void recordsOnlyEnteredCommandsAndLoadsThemForUpDownNavigation(@TempDir Path directory)
            throws IOException {
        Path file = directory.resolve("history.jim");
        CommandHistory initialHistory = new CommandHistory(file, 1000);
        initialHistory.append("q!");
        Editor editor = new Editor(null, ClipboardRegisters.inMemory(), initialHistory);

        press(editor, ':');
        type(editor, "q!");
        assertEquals(java.util.List.of("q!"), initialHistory.entries());
        press(editor, KeyType.ArrowUp);
        assertEquals(":q!", editor.getCommandLine());
        press(editor, KeyType.ArrowDown);
        assertEquals(":q!", editor.getCommandLine());
        press(editor, KeyType.Enter);
        assertEquals(java.util.List.of("q!", "q!"), initialHistory.entries());

        CommandHistory reloaded = new CommandHistory(file, 1000);
        assertEquals(java.util.List.of("q!", "q!"), reloaded.entries());
    }

    @Test
    void supportsLeftAndRightArrowsWhileEditingCommands() {
        Editor editor = new Editor();

        press(editor, ':');
        type(editor, "q!");
        press(editor, KeyType.ArrowLeft);
        press(editor, 'x');
        assertEquals(":qx!", editor.getCommandLine());
        press(editor, KeyType.ArrowRight);
        press(editor, 'y');
        assertEquals(":qx!y", editor.getCommandLine());
    }

    @Test
    void historyNavigationPreservesSearchPrefix() {
        Editor editor = new Editor();
        editor.getBuffer().setText("one");

        press(editor, '/');
        type(editor, "o");
        press(editor, KeyType.ArrowUp);

        assertEquals("/o", editor.getCommandLine());
    }

    private static void type(Editor editor, String text) {
        for (char character : text.toCharArray()) {
            press(editor, character);
        }
    }

    private static void press(Editor editor, char character) {
        editor.handleKey(new KeyStroke(character, false, false));
    }

    private static void press(Editor editor, KeyType keyType) {
        editor.handleKey(new KeyStroke(keyType));
    }
}
