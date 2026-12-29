package com.aospro.jim.buffer;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TextBufferTest {
    @Test
    void insertsTextAndSplitsLines() {
        TextBuffer buffer = new TextBuffer();
        buffer.insert(0, 0, 'a');
        buffer.insert(0, 1, 'b');
        buffer.insertNewline(0, 1);
        buffer.insert(1, 0, 'c');

        assertEquals(2, buffer.getLineCount());
        assertEquals("a", buffer.getLine(0));
        assertEquals("cb", buffer.getLine(1));
    }

    @Test
    void deletesCharactersAndJoinsLines() {
        TextBuffer buffer = new TextBuffer();
        buffer.insert(0, 0, 'a');
        buffer.insertNewline(0, 1);
        buffer.insert(1, 0, 'b');

        buffer.deleteBefore(1, 1);
        assertEquals("", buffer.getLine(1));

        buffer.joinWithPrevious(1);
        assertEquals(1, buffer.getLineCount());
        assertEquals("a", buffer.getLine(0));
    }

    @Test
    void preservesLineEndingAndTrailingNewlineWhenLoadingText() {
        TextBuffer buffer = new TextBuffer();
        String text = "café\r\nsecond line\r\n";

        buffer.setText(text);

        assertEquals(3, buffer.getLineCount());
        assertEquals("café", buffer.getLine(0));
        assertEquals("", buffer.getLine(2));
        assertEquals(text, buffer.getText());
    }

    @Test
    void growsAndMovesTheGapWhilePreservingLineEnding() {
        TextBuffer buffer = new TextBuffer();
        String text = "x".repeat(200) + "\r\nend";
        buffer.setText(text);

        buffer.insert(0, 100, 'y');
        buffer.deleteRange(0, 50, 0, 151);

        assertEquals("x".repeat(100) + "\r\nend", buffer.getText());
    }

    @Test
    void rejectsInvalidPositionsAndNewlineCharacters() {
        TextBuffer buffer = new TextBuffer();

        assertThrows(IndexOutOfBoundsException.class, () -> buffer.insert(0, 1, 'x'));
        assertThrows(IllegalArgumentException.class, () -> buffer.insert(0, 0, '\n'));
        assertThrows(IndexOutOfBoundsException.class, () -> buffer.joinWithPrevious(0));
    }
}
