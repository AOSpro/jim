package com.aospro.jim.states;

public final class CommandState {
    private final StringBuilder command = new StringBuilder();
    private int cursor;

    public String getText() {
        return command.toString();
    }

    public boolean isEmpty() {
        return command.isEmpty();
    }

    public char getPrefix() {
        return command.isEmpty() ? ':' : command.charAt(0);
    }

    public String getRawText() {
        return command.length() > 1 ? command.substring(1) : "";
    }

    public int getCursor() {
        return cursor;
    }

    public void start(char prefix) {
        command.setLength(0);
        command.append(prefix);
        cursor = command.length();
    }

    public void clear() {
        command.setLength(0);
        cursor = 0;
    }

    public void append(char character) {
        command.insert(cursor, character);
        cursor++;
    }

    public void set(String value) {
        char prefix = getPrefix();
        command.setLength(1);
        command.setCharAt(0, prefix);
        command.append(value);
        cursor = command.length();
    }

    public void moveCursor(int offset) {
        cursor = Math.max(1, Math.min(command.length(), cursor + offset));
    }

    public boolean backspace() {
        if (cursor > 1) {
            command.deleteCharAt(cursor - 1);
            cursor--;
            return true;
        }
        return false;
    }

    public void deleteAtCursor() {
        if (cursor < command.length()) {
            command.deleteCharAt(cursor);
        }
    }
}
