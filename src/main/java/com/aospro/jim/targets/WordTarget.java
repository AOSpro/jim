package com.aospro.jim.targets;

import com.aospro.jim.buffer.TextBuffer;
public final class WordTarget implements Target {
    public WordTarget() {
    }

    public WordTarget(boolean before) {
    }

    @Override
    public TextRange resolve(TextBuffer buffer, int cursorRow, int cursorColumn) {
        String line = buffer.getLine(cursorRow);
        int column = Math.max(0, Math.min(cursorColumn, line.length()));
        if (column >= line.length()) {
            column = Math.max(0, line.length() - 1);
        }
        if (column < line.length() && !isWordCharacter(line.charAt(column))) {
            while (column < line.length() && !isWordCharacter(line.charAt(column))) {
                column++;
            }
            if (column >= line.length()) {
                while (column > 0 && !isWordCharacter(line.charAt(column - 1))) {
                    column--;
                }
                column = 0;
            }
        }
        if (column >= line.length()) {
            return new TextRange(
                    buffer.offsetAt(cursorRow, line.length()),
                    buffer.offsetAt(cursorRow, line.length()));
        }
        int startColumn = column;
        while (startColumn > 0 && isWordCharacter(line.charAt(startColumn - 1))) {
            startColumn--;
        }
        int endColumn = column;
        while (endColumn < line.length() && isWordCharacter(line.charAt(endColumn))) {
            endColumn++;
        }
        return new TextRange(
                buffer.offsetAt(cursorRow, startColumn),
                buffer.offsetAt(cursorRow, endColumn));
    }

    private static boolean isWordCharacter(char character) {
        return Character.isLetterOrDigit(character) || character == '_';
    }
}
