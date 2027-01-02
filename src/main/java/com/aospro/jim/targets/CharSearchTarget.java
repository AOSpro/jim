package com.aospro.jim.targets;

import com.aospro.jim.buffer.TextBuffer;

public final class CharSearchTarget implements Target {
    private final char sought;
    private final boolean forward;

    public CharSearchTarget(char sought, boolean forward) {
        this.sought = sought;
        this.forward = forward;
    }

    @Override
    public TextRange resolve(TextBuffer buffer, int cursorRow, int cursorColumn) {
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
            return new TextRange(
                    buffer.offsetAt(cursorRow, cursorColumn),
                    buffer.offsetAt(cursorRow, cursorColumn));
        }
        int start = forward ? cursorColumn : found;
        int end = forward ? found + 1 : cursorColumn;
        return new TextRange(
                buffer.offsetAt(cursorRow, start),
                buffer.offsetAt(cursorRow, end));
    }
}
