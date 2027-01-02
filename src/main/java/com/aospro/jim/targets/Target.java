package com.aospro.jim.targets;

import com.aospro.jim.buffer.TextBuffer;

public interface Target {
    TextRange resolve(TextBuffer buffer, int cursorRow, int cursorColumn);

    default TextRange resolve(TextBuffer buffer, TextBuffer.Position cursor) {
        return resolve(buffer, cursor.row(), cursor.column());
    }

    default TextRange resolve(
            TextBuffer buffer,
            int cursorRow,
            int cursorColumn,
            boolean before) {
        return resolve(buffer, cursorRow, cursorColumn);
    }
}
