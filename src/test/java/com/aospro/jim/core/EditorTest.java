package com.aospro.jim.core;

import com.googlecode.lanterna.input.KeyStroke;
import com.googlecode.lanterna.input.KeyType;
import org.junit.jupiter.api.Test;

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
    void commandModeReportsUnsupportedSaveAndAcceptsQuit() {
        Editor editor = new Editor();
        press(editor, ':');
        press(editor, 'w');
        press(editor, KeyType.Enter);

        assertEquals(EditorMode.NORMAL, editor.getMode());
        assertEquals("File saving is not implemented yet", editor.getStatusMessage());
        assertFalse(editor.shouldQuit());

        press(editor, ':');
        press(editor, 'q');
        press(editor, KeyType.Enter);
        assertTrue(editor.shouldQuit());
    }

    private static void press(Editor editor, char character) {
        editor.handleKey(new KeyStroke(character, false, false));
    }

    private static void press(Editor editor, KeyType keyType) {
        editor.handleKey(new KeyStroke(keyType));
    }
}
