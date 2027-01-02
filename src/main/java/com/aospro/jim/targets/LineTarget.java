package com.aospro.jim.targets;

import com.aospro.jim.buffer.TextBuffer;

public final class LineTarget implements Target {
    @Override
    public TextRange resolve(TextBuffer buffer, int cursorRow, int cursorColumn) {
        int row = Math.max(0, Math.min(cursorRow, buffer.lineCount() - 1));
        return new TextRange(
                buffer.lineStartOffset(row),
                buffer.lineEndOffset(row));
    }
}
