package com.aospro.jim.behaviors;

import com.aospro.jim.buffer.TextBuffer;

public final class MotionBehavior {
    private MotionBehavior() {
    }

    public static boolean isWordCharacter(char character) {
        return Character.isLetterOrDigit(character) || character == '_';
    }

    public static int nextWordStart(TextBuffer buffer, int row, int column) {
        String line = buffer.getLine(row);
        int index = Math.min(column, line.length());
        while (index < line.length() && Character.isWhitespace(line.charAt(index))) {
            index++;
        }
        if (index < line.length()) {
            boolean word = isWordCharacter(line.charAt(index));
            while (index < line.length()
                    && isWordCharacter(line.charAt(index)) == word
                    && !Character.isWhitespace(line.charAt(index))) {
                index++;
            }
        }
        while (index < line.length() && Character.isWhitespace(line.charAt(index))) {
            index++;
        }
        return index;
    }

    public static int nextWordEnd(TextBuffer buffer, int row, int column) {
        String line = buffer.getLine(row);
        int index = Math.min(column, line.length());
        if (index < line.length() && isWordCharacter(line.charAt(index))) {
            while (index < line.length() && isWordCharacter(line.charAt(index))) {
                index++;
            }
        } else {
            while (index < line.length() && !isWordCharacter(line.charAt(index))) {
                index++;
            }
        }
        return index;
    }

    public static int previousWordStart(TextBuffer buffer, int row, int column) {
        String line = buffer.getLine(row);
        int index = Math.max(0, Math.min(column, line.length()) - 1);
        while (index > 0 && Character.isWhitespace(line.charAt(index))) {
            index--;
        }
        while (index > 0 && isWordCharacter(line.charAt(index))
                && isWordCharacter(line.charAt(index - 1))) {
            index--;
        }
        while (index > 0 && !isWordCharacter(line.charAt(index))) {
            index--;
        }
        while (index > 0 && isWordCharacter(line.charAt(index - 1))) {
            index--;
        }
        return index;
    }
}
