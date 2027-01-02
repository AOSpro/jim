package com.aospro.jim.buffer;

public final class TextBuffer {
    private final GapBuffer text = new GapBuffer();
    private String lineEnding = "\n";
    private long revision;

    public int length() {
        return text.length();
    }

    public int lineCount() {
        return getLineCount();
    }

    public int lineStartOffset(int row) {
        return lineStart(row);
    }

    public int lineEndOffset(int row) {
        int start = lineStart(row);
        int end = start;
        while (end < text.length() && text.charAt(end) != '\n') {
            end++;
        }
        return end;
    }

    public int getLineCount() {
        int lines = 1;
        for (int index = 0; index < text.length(); index++) {
            if (text.charAt(index) == '\n') {
                lines++;
            }
        }
        return lines;
    }

    public String getLine(int row) {
        int start = lineStart(row);
        int end = start;
        while (end < text.length() && text.charAt(end) != '\n') {
            end++;
        }
        return text.substring(start, end);
    }

    public int getLineLength(int row) {
        return getLine(row).length();
    }

    public long getRevision() {
        return revision;
    }

    public String getText() {
        return text.substring(0, text.length()).replace("\n", lineEnding);
    }

    public String getLogicalText() {
        return text.substring(0, text.length());
    }

    public void setText(String value) {
        if (value == null) {
            throw new NullPointerException("text");
        }

        lineEnding = detectLineEnding(value);
        setLogicalText(value.replace("\r\n", "\n").replace('\r', '\n'));
    }

    public void setLogicalText(String value) {
        if (value == null) {
            throw new NullPointerException("text");
        }
        text.setText(value);
        revision++;
    }

    public void insert(int row, int column, char character) {
        if (character == '\n' || character == '\r') {
            throw new IllegalArgumentException("Use insertNewline to add a line break");
        }
        text.insert(offsetAt(row, column), character);
        revision++;
    }

    public void insertNewline(int row, int column) {
        text.insert(offsetAt(row, column), '\n');
        revision++;
    }

    public void deleteBefore(int row, int column) {
        int lineLength = getLineLength(row);
        if (column < 1 || column > lineLength) {
            throw new IndexOutOfBoundsException("Column must point after a character");
        }
        int offset = offsetAt(row, column);
        text.delete(offset - 1, offset);
        revision++;
    }

    public void joinWithPrevious(int row) {
        if (row < 1 || row >= getLineCount()) {
            throw new IndexOutOfBoundsException("Row must have a previous line");
        }
        int start = lineStart(row) - 1;
        text.delete(start, start + 1);
        revision++;
    }

    public void deleteRange(int startRow, int startColumn, int endRow, int endColumn) {
        int start = offsetAt(startRow, startColumn);
        int end = offsetAt(endRow, endColumn);
        deleteRangeByOffset(start, end);
    }

    public void deleteRangeByOffset(int start, int end) {
        if (start < 0 || end < start || end > text.length()) {
            throw new IndexOutOfBoundsException("Range is outside the text buffer");
        }
        if (start != end) {
            text.delete(start, end);
            revision++;
        }
    }

    public char charAt(int offset) {
        return text.charAt(offset);
    }

    public int offsetAt(int row, int column) {
        int start = lineStart(row);
        int lineLength = getLineLength(row);
        if (column < 0 || column > lineLength) {
            throw new IndexOutOfBoundsException("Column is outside the line");
        }
        return start + column;
    }

    public Position positionAt(int offset) {
        if (offset < 0 || offset > text.length()) {
            throw new IndexOutOfBoundsException("Index is outside the text buffer");
        }
        int row = 0;
        int lineStart = 0;
        for (int index = 0; index < offset; index++) {
            if (text.charAt(index) == '\n') {
                row++;
                lineStart = index + 1;
            }
        }
        return new Position(row, offset - lineStart);
    }

    private int lineStart(int row) {
        if (row < 0) {
            throw new IndexOutOfBoundsException("Row is outside the text buffer");
        }
        int currentRow = 0;
        for (int index = 0; index < text.length(); index++) {
            if (currentRow == row) {
                return index;
            }
            if (text.charAt(index) == '\n') {
                currentRow++;
            }
        }
        if (currentRow == row) {
            return text.length();
        }
        throw new IndexOutOfBoundsException("Row is outside the text buffer");
    }

    private static String detectLineEnding(String value) {
        for (int index = 0; index < value.length(); index++) {
            char character = value.charAt(index);
            if (character == '\r') {
                return index + 1 < value.length() && value.charAt(index + 1) == '\n'
                        ? "\r\n"
                        : "\r";
            }
            if (character == '\n') {
                return "\n";
            }
        }
        return "\n";
    }

    public record Position(int row, int column) {
    }
}
