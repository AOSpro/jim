package com.aospro.jim.behaviors;

import com.aospro.jim.buffer.TextBuffer;

public final class CursorBehavior {
    private CursorBehavior() {
    }

    public record Position(int row, int column) {
    }

    public record PositionResult(Position position, String statusMessage) {
    }

    public static Position moveHorizontal(
            TextBuffer buffer,
            int row,
            int column,
            int offset,
            boolean allowEndOfLine) {
        int lineLength = buffer.getLineLength(row);
        int maximumColumn = allowEndOfLine
                ? lineLength
                : Math.max(0, lineLength - 1);
        int nextColumn = Math.max(0, Math.min(column + offset, maximumColumn));
        return new Position(row, nextColumn);
    }

    public static Position moveVertical(
            TextBuffer buffer,
            int row,
            int column,
            int offset,
            boolean allowEndOfLine) {
        int nextRow = Math.max(0, Math.min(row + offset, buffer.getLineCount() - 1));
        Position position = clamp(buffer, nextRow, column, allowEndOfLine);
        return position;
    }

    public static Position moveWord(
            TextBuffer buffer,
            int row,
            int column,
            int direction) {
        int nextColumn = direction > 0
                ? MotionBehavior.nextWordStart(buffer, row, column)
                : MotionBehavior.previousWordStart(buffer, row, column);
        return clamp(buffer, row, nextColumn, false);
    }

    public static PositionResult jumpToCharacter(
            TextBuffer buffer,
            int row,
            int column,
            char sought,
            boolean forward) {
        String line = buffer.getLine(row);
        int found = -1;
        if (forward) {
            for (int index = column + 1; index < line.length(); index++) {
                if (line.charAt(index) == sought) {
                    found = index;
                    break;
                }
            }
        } else {
            for (int index = column - 1; index >= 0; index--) {
                if (line.charAt(index) == sought) {
                    found = index;
                    break;
                }
            }
        }
        if (found >= 0) {
            return new PositionResult(new Position(row, found), "");
        }
        return new PositionResult(new Position(row, column),
                "Character not found: " + sought);
    }

    public static PositionResult finishGoto(TextBuffer buffer, String digits) {
        if (digits.isEmpty()) {
            return new PositionResult(new Position(0, 0), "");
        }
        try {
            int line = Integer.parseInt(digits);
            if (line >= 1 && line <= buffer.getLineCount()) {
                return new PositionResult(new Position(line - 1, 0), "");
            }
            return new PositionResult(new Position(0, 0),
                    "Line target out of range: " + digits);
        } catch (NumberFormatException e) {
            return new PositionResult(new Position(0, 0), "Invalid line number");
        }
    }

    public static Position gotoLastLine(TextBuffer buffer) {
        return new Position(buffer.getLineCount() - 1, 0);
    }

    public static Position clamp(
            TextBuffer buffer,
            int row,
            int column,
            boolean allowEndOfLine) {
        int lineLength = buffer.getLineLength(row);
        int maximumColumn = allowEndOfLine
                ? lineLength
                : Math.max(0, lineLength - 1);
        return new Position(
                row,
                Math.max(0, Math.min(column, maximumColumn)));
    }
}
