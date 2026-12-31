package com.aospro.jim.actions;

import com.aospro.jim.buffer.TextBuffer;
import com.aospro.jim.behaviors.MotionBehavior;
import com.aospro.jim.io.ClipboardRegisters;

import java.io.IOException;

public final class ClipboardAction {
    private ClipboardAction() {
    }

    public record Result(
            TextBuffer buffer,
            int cursorRow,
            int cursorColumn,
            String statusMessage,
            boolean changed) {
    }

    public static Result execute(
            TextBuffer buffer,
            int cursorRow,
            int cursorColumn,
            ClipboardRegisters clipboard,
            ActionTargetParser.Command command) {
        String target = command.target();
        int targetRow = cursorRow;
        if (target.startsWith("g")) {
            try {
                targetRow = Integer.parseInt(target.substring(1)) - 1;
            } catch (NumberFormatException e) {
                return new Result(buffer, cursorRow, cursorColumn,
                        "Invalid line target: " + target, false);
            }
            if (targetRow < 0 || targetRow >= buffer.getLineCount()) {
                return new Result(buffer, cursorRow, cursorColumn,
                        "Line target out of range: " + target, false);
            }
        }

        Range range = rangeFor(buffer, cursorRow, cursorColumn, command);
        char action = Character.toLowerCase(command.action());
        if (action == 'p') {
            return paste(buffer, cursorRow, cursorColumn, clipboard, command, targetRow);
        }
        if (range == null) {
            return new Result(buffer, cursorRow, cursorColumn, "", false);
        }

        String value = buffer.getLogicalText().substring(range.start(), range.end());
        if (action == 'c' || action == 'x') {
            String clipboardStatus = writeClipboard(clipboard, command.register(), value);
            if (!clipboardStatus.isEmpty()) {
                return new Result(buffer, cursorRow, cursorColumn, clipboardStatus, false);
            }
        }
        if (action == 'x' || action == 'd') {
            String text = buffer.getLogicalText();
            buffer.deleteRangeByOffset(range.start(), range.end());
            TextBuffer.Position position = buffer.positionAt(range.start());
            return new Result(buffer, position.row(), position.column(), "", true);
        }
        return new Result(buffer, cursorRow, cursorColumn, "", false);
    }

    private static String writeClipboard(
            ClipboardRegisters clipboard,
            String register,
            String value) {
        try {
            boolean systemAvailable;
            if ("+".equals(register)) {
                clipboard.setLatest(value);
                systemAvailable = clipboard.setSystemClipboard(value);
            } else {
                clipboard.saveRegister(register, value);
                systemAvailable = true;
            }
            return systemAvailable
                    ? ""
                    : "Copied to register " + register + "; system clipboard unavailable";
        } catch (IOException e) {
            return "Clipboard save failed: " + e.getMessage();
        }
    }

    private static Result paste(
            TextBuffer buffer,
            int cursorRow,
            int cursorColumn,
            ClipboardRegisters clipboard,
            ActionTargetParser.Command command,
            int targetRow) {
        String register = command.register();
        String value = clipboard.get(register);
        if (value.isEmpty() && "+".equals(register)) {
            value = clipboard.get("0");
        }
        if (value.isEmpty()) {
            return new Result(buffer, cursorRow, cursorColumn, "", false);
        }

        int offset;
        if (command.target().startsWith("g")) {
            offset = buffer.offsetAt(targetRow, 0);
        } else if (command.target().equals("l")) {
            if (command.before()) {
                offset = buffer.offsetAt(cursorRow, 0);
            } else if (cursorRow + 1 < buffer.getLineCount()) {
                offset = buffer.offsetAt(cursorRow + 1, 0);
            } else {
                offset = buffer.getLogicalText().length();
                if (!value.endsWith("\n") && offset > 0) {
                    value = "\n" + value;
                }
            }
        } else if (command.target().equals("w") || command.target().equals("W")) {
            int column = command.before()
                    ? MotionBehavior.previousWordStart(buffer, cursorRow, cursorColumn)
                    : MotionBehavior.nextWordStart(buffer, cursorRow, cursorColumn);
            offset = buffer.offsetAt(cursorRow, column);
        } else {
            offset = buffer.offsetAt(cursorRow, cursorColumn);
        }

        String fullText = buffer.getLogicalText();
        buffer.setLogicalText(fullText.substring(0, offset) + value
                + fullText.substring(offset));
        TextBuffer.Position position = buffer.positionAt(offset + value.length());
        return new Result(buffer, position.row(), position.column(), "", true);
    }

    private record Range(int start, int end) {
    }

    private static Range rangeFor(
            TextBuffer buffer,
            int cursorRow,
            int cursorColumn,
            ActionTargetParser.Command command) {
        String target = command.target();
        if (target.startsWith("g") || target.matches("\\d+")) {
            int row;
            try {
                row = Integer.parseInt(target.startsWith("g")
                        ? target.substring(1) : target) - 1;
            } catch (NumberFormatException e) {
                return null;
            }
            if (row < 0 || row >= buffer.getLineCount()) {
                return null;
            }
            int start = buffer.offsetAt(row, 0);
            int end = start + buffer.getLineLength(row);
            if (row + 1 < buffer.getLineCount()) {
                end++;
            } else if (row > 0) {
                start = buffer.offsetAt(row - 1, buffer.getLineLength(row - 1));
            }
            return new Range(start, end);
        }
        if (target.equals("l")) {
            int start = buffer.offsetAt(cursorRow, 0);
            int end = start + buffer.getLineLength(cursorRow);
            if (cursorRow + 1 < buffer.getLineCount()) {
                end++;
            } else if (cursorRow > 0) {
                start = buffer.offsetAt(cursorRow - 1, buffer.getLineLength(cursorRow - 1));
            }
            return new Range(start, end);
        }
        if (target.equals("w") || target.equals("W")) {
            int startColumn = command.before()
                    ? MotionBehavior.previousWordStart(buffer, cursorRow, cursorColumn)
                    : cursorColumn;
            int endColumn = command.before()
                    ? cursorColumn
                    : MotionBehavior.nextWordEnd(buffer, cursorRow, cursorColumn);
            int start = buffer.offsetAt(cursorRow, startColumn);
            int end = buffer.offsetAt(cursorRow, endColumn);
            return start == end ? null : new Range(start, end);
        }
        if (target.startsWith("f") || target.startsWith("F")) {
            boolean forward = target.charAt(0) == 'f';
            char sought = target.charAt(1);
            String line = buffer.getLine(cursorRow);
            int found = -1;
            if (forward) {
                for (int column = cursorColumn + 1; column < line.length(); column++) {
                    if (line.charAt(column) == sought) {
                        found = column;
                        break;
                    }
                }
            } else {
                for (int column = cursorColumn - 1; column >= 0; column--) {
                    if (line.charAt(column) == sought) {
                        found = column;
                        break;
                    }
                }
            }
            if (found < 0) {
                return null;
            }
            int start = buffer.offsetAt(cursorRow, forward ? cursorColumn : found);
            int end = buffer.offsetAt(cursorRow, forward ? found + 1 : cursorColumn);
            return new Range(start, end);
        }
        if (target.equals("b")) {
            int start = buffer.offsetAt(cursorRow, 0);
            int end = buffer.offsetAt(cursorRow, cursorColumn);
            return new Range(start, end);
        }
        return null;
    }
}
