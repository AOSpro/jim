package com.aospro.jim.core;

import com.googlecode.lanterna.input.KeyStroke;
import com.googlecode.lanterna.input.KeyType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EditorTest {
    @Test
    void entersInsertModeEditsTextAndReturnsToNormalMode() {
        Editor editor = new Editor();

        press(editor, 'i');
        press(editor, 'a');
        press(editor, 'b');
        press(editor, KeyType.Enter);
        press(editor, 'c');
        press(editor, KeyType.Escape);

        assertEquals(EditorMode.NORMAL, editor.getMode());
        assertEquals("ab", editor.getBuffer().getLine(0));
        assertEquals("c", editor.getBuffer().getLine(1));
        assertEquals(1, editor.getCursorRow());
        assertEquals(0, editor.getCursorColumn());
    }

    @Test
    void normalModeNavigationStaysWithinBufferBounds() {
        Editor editor = new Editor();
        press(editor, 'i');
        press(editor, 'a');
        press(editor, 'b');
        press(editor, KeyType.Enter);
        press(editor, 'c');
        press(editor, KeyType.Escape);
        press(editor, 'j');
        press(editor, 'l');

        assertEquals(1, editor.getCursorRow());
        assertEquals(0, editor.getCursorColumn());
        press(editor, 'k');
        press(editor, 'h');
        assertEquals(0, editor.getCursorRow());
        assertEquals(0, editor.getCursorColumn());
    }

    @Test
    void opensAndSavesUtf8FileWithItsLineEndings(@TempDir Path directory) throws IOException {
        Path file = directory.resolve("notes.txt");
        String originalText = "café\r\nsecond line\r\n";
        Files.writeString(file, originalText, StandardCharsets.UTF_8);

        Editor editor = new Editor();
        editor.openFile(file);

        assertEquals("notes.txt", editor.getFileName());
        assertEquals(originalText, editor.getBuffer().getText());
        assertFalse(editor.isModified());

        press(editor, 'i');
        press(editor, '!');
        press(editor, KeyType.Escape);
        assertTrue(editor.isModified());

        typeCommand(editor, "w");

        assertEquals("!café\r\nsecond line\r\n",
                Files.readString(file, StandardCharsets.UTF_8));
        assertFalse(editor.isModified());
        assertEquals("Wrote notes.txt", editor.getStatusMessage());
    }

    @Test
    void writeAndQuitCanCreateANewFile(@TempDir Path directory) throws IOException {
        Path file = directory.resolve("new file.txt");
        Editor editor = new Editor();
        press(editor, 'i');
        press(editor, 'n');
        press(editor, 'e');
        press(editor, 'w');
        press(editor, KeyType.Escape);

        typeCommand(editor, "wq " + file);

        assertTrue(editor.shouldQuit());
        assertEquals("new", Files.readString(file, StandardCharsets.UTF_8));
        assertFalse(editor.isModified());
    }

    @Test
    void refusesToQuitWithUnsavedChangesButAllowsForcedQuit() {
        Editor editor = new Editor();
        press(editor, 'i');
        press(editor, 'x');
        press(editor, KeyType.Escape);

        typeCommand(editor, "q");

        assertFalse(editor.shouldQuit());
        assertEquals("Unsaved changes (use :w or :q! to quit)", editor.getStatusMessage());

        typeCommand(editor, "q!");
        assertTrue(editor.shouldQuit());
    }

    @Test
    void failedSaveKeepsTheBufferDirty(@TempDir Path directory) throws IOException {
        Path file = directory.resolve("notes.txt");
        Files.writeString(file, "text", StandardCharsets.UTF_8);
        Editor editor = new Editor();
        editor.openFile(file);
        press(editor, 'i');
        press(editor, '!');
        press(editor, KeyType.Escape);

        typeCommand(editor, "w " + directory);

        assertTrue(editor.isModified());
        assertTrue(editor.getStatusMessage().startsWith("Write failed:"));
    }

    @Test
    void helpPageCanBeDismissedWithoutForwardingItsKey() {
        Editor editor = new Editor();
        typeCommand(editor, "help");

        assertTrue(editor.isHelpVisible());
        assertEquals(EditorMode.NORMAL, editor.getMode());

        press(editor, 'i');
        assertFalse(editor.isHelpVisible());
        assertEquals(EditorMode.NORMAL, editor.getMode());
        assertEquals("", editor.getBuffer().getLine(0));

        press(editor, 'i');
        assertEquals(EditorMode.INSERT, editor.getMode());
    }

    private static void typeCommand(Editor editor, String command) {
        press(editor, ':');
        for (char character : command.toCharArray()) {
            press(editor, character);
        }
        press(editor, KeyType.Enter);
    }

    private static void press(Editor editor, char character) {
        editor.handleKey(new KeyStroke(character, false, false));
    }

    private static void press(Editor editor, KeyType keyType) {
        editor.handleKey(new KeyStroke(keyType));
    }
}
