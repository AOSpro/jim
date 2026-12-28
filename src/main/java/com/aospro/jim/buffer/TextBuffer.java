package com.aospro.jim.buffer;

import java.util.ArrayList;
import java.util.List;

public final class TextBuffer {
    private final List<StringBuilder> lines = new ArrayList<>();
    private String lineEnding = "\n";
    private long revision;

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

    public long getRevision() {
        return revision;
    }

    public String getText() {
        StringBuilder text = new StringBuilder();
        for (int row = 0; row < lines.size(); row++) {
            if (row > 0) {
                text.append(lineEnding);
            }
            text.append(lines.get(row));
        }
        return text.toString();
    }

    public void setText(String text) {
        if (text == null) {
            throw new NullPointerException("text");
        }

        lineEnding = detectLineEnding(text);
        String normalized = text.replace("\r\n", "\n").replace('\r', '\n');
        lines.clear();
        for (String line : normalized.split("\n", -1)) {
            lines.add(new StringBuilder(line));
        }
        revision++;
    }

    public void insert(int row, int column, char character) {
        if (character == '\n' || character == '\r') {
            throw new IllegalArgumentException("Use insertNewline to add a line break");
        }
        StringBuilder line = lineAt(row);
        checkColumn(column, line.length());
        line.insert(column, character);
        revision++;
    }

    public void insertNewline(int row, int column) {
        StringBuilder line = lineAt(row);
        checkColumn(column, line.length());
        StringBuilder remainder = new StringBuilder(line.substring(column));
        line.delete(column, line.length());
        lines.add(row + 1, remainder);
        revision++;
    }

    public void deleteBefore(int row, int column) {
        StringBuilder line = lineAt(row);
        if (column < 1 || column > line.length()) {
            throw new IndexOutOfBoundsException("Column must point after a character");
        }
        line.deleteCharAt(column - 1);
        revision++;
    }

    public void joinWithPrevious(int row) {
        if (row < 1 || row >= lines.size()) {
            throw new IndexOutOfBoundsException("Row must have a previous line");
        }
        lines.get(row - 1).append(lines.remove(row));
        revision++;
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

    private static String detectLineEnding(String text) {
        for (int i = 0; i < text.length(); i++) {
            char character = text.charAt(i);
            if (character == '\r') {
                return i + 1 < text.length() && text.charAt(i + 1) == '\n'
                        ? "\r\n"
                        : "\r";
            }
            if (character == '\n') {
                return "\n";
            }
        }
        return "\n";
    }
}
