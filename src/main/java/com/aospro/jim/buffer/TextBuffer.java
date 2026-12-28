package com.aospro.jim.buffer;

import java.util.ArrayList;
import java.util.List;

public final class TextBuffer {
    private final List<StringBuilder> lines = new ArrayList<>();

    public TextBuffer() {
        lines.add(new StringBuilder());
    }

    public int getLineCount() {
        return lines.size();
    }

    public String getLine(int row) {
        return lineAt(row).toString();
    }

    public int getLineLength(int row) {
        return lineAt(row).length();
    }

    public void insert(int row, int column, char character) {
        if (character == '\n' || character == '\r') {
            throw new IllegalArgumentException("Use insertNewline to add a line break");
        }
        StringBuilder line = lineAt(row);
        checkColumn(column, line.length());
        line.insert(column, character);
    }

    public void insertNewline(int row, int column) {
        StringBuilder line = lineAt(row);
        checkColumn(column, line.length());
        StringBuilder remainder = new StringBuilder(line.substring(column));
        line.delete(column, line.length());
        lines.add(row + 1, remainder);
    }

    public void deleteBefore(int row, int column) {
        StringBuilder line = lineAt(row);
        if (column < 1 || column > line.length()) {
            throw new IndexOutOfBoundsException("Column must point after a character");
        }
        line.deleteCharAt(column - 1);
    }

    public void joinWithPrevious(int row) {
        if (row < 1 || row >= lines.size()) {
            throw new IndexOutOfBoundsException("Row must have a previous line");
        }
        lines.get(row - 1).append(lines.remove(row));
    }

    private StringBuilder lineAt(int row) {
        if (row < 0 || row >= lines.size()) {
            throw new IndexOutOfBoundsException("Row is outside the text buffer");
        }
        return lines.get(row);
    }

    private static void checkColumn(int column, int lineLength) {
        if (column < 0 || column > lineLength) {
            throw new IndexOutOfBoundsException("Column is outside the line");
        }
    }
}
