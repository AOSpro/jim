package com.aospro.jim.actions;

import com.aospro.jim.buffer.TextBuffer;

public final class TextEditingActions {
    private TextEditingActions() {
    }

    public record Result(int row, int column, boolean changed) {
    }

    public static Result insertCharacter(TextBuffer buffer, int row, int column, char character) {
        buffer.insert(row, column, character);
        return new Result(row, column + 1, true);
    }

    public static Result insertNewline(TextBuffer buffer, int row, int column) {
        buffer.insertNewline(row, column);
        return new Result(row + 1, 0, true);
    }

    public static Result deleteAtCursor(TextBuffer buffer, int row, int column) {
        if (column >= buffer.getLineLength(row)) {
            return new Result(row, column, false);
        }
        buffer.deleteBefore(row, column + 1);
        return new Result(row, column, true);
    }

    public static Result backspace(TextBuffer buffer, int row, int column) {
        if (column > 0) {
            buffer.deleteBefore(row, column);
            return new Result(row, column - 1, true);
        }
        if (row > 0) {
            int previousColumn = buffer.getLineLength(row - 1);
            buffer.joinWithPrevious(row);
            return new Result(row - 1, previousColumn, true);
        }
        return new Result(row, column, false);
    }
}
