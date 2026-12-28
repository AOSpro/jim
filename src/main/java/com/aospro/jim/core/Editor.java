package com.aospro.jim.core;

import com.aospro.jim.buffer.TextBuffer;
import com.aospro.jim.io.FileIO;
import com.googlecode.lanterna.input.KeyStroke;
import com.googlecode.lanterna.input.KeyType;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.Objects;

public final class Editor {
    private final TextBuffer buffer = new TextBuffer();
    private final StringBuilder command = new StringBuilder();
    private Path filePath;
    private long savedRevision = buffer.getRevision();
    private EditorMode mode = EditorMode.NORMAL;
    private String statusMessage = "";
    private int cursorRow;
    private int cursorColumn;
    private boolean shouldQuit;
    private boolean helpVisible;

    public TextBuffer getBuffer() {
        return buffer;
    }

    public EditorMode getMode() {
        return mode;
    }

    public int getCursorRow() {
        return cursorRow;
    }

    public int getCursorColumn() {
        return cursorColumn;
    }

    public String getCommandLine() {
        return command.toString();
    }

    public String getStatusMessage() {
        return statusMessage;
    }

    public String getFileName() {
        return filePath == null ? "No Name" : filePath.getFileName().toString();
    }

    public boolean isModified() {
        return savedRevision != buffer.getRevision();
    }

    public boolean shouldQuit() {
        return shouldQuit;
    }

    public boolean isHelpVisible() {
        return helpVisible;
    }

    public void openFile(Path path) throws IOException {
        Path normalizedPath = Objects.requireNonNull(path, "path").toAbsolutePath().normalize();
        boolean exists = Files.exists(normalizedPath);
        if (!exists && !Files.notExists(normalizedPath)) {
            throw new IOException("Cannot determine whether the path exists: " + normalizedPath);
        }
        if (exists && !Files.isRegularFile(normalizedPath)) {
            throw new IOException("Not a regular file: " + normalizedPath);
        }

        String text = exists ? FileIO.readUtf8(normalizedPath) : "";
        buffer.setText(text);
        filePath = normalizedPath;
        savedRevision = buffer.getRevision();
        cursorRow = 0;
        cursorColumn = 0;
        statusMessage = exists
                ? "Opened " + getFileName()
                : "New file: " + getFileName();
    }

    public void handleKey(KeyStroke key) {
        Objects.requireNonNull(key, "key");
        if (key.getKeyType() == KeyType.EOF) {
            shouldQuit = true;
            return;
        }
        if (helpVisible) {
            helpVisible = false;
            statusMessage = "";
            return;
        }

        switch (mode) {
            case NORMAL -> handleNormalKey(key);
            case INSERT -> handleInsertKey(key);
            case COMMAND -> handleCommandKey(key);
        }
    }

    private void handleNormalKey(KeyStroke key) {
        Character character = key.getCharacter();
        if (key.getKeyType() == KeyType.Character && character != null) {
            switch (character) {
                case 'h' -> moveHorizontal(-1, false);
                case 'j' -> moveVertical(1);
                case 'k' -> moveVertical(-1);
                case 'l' -> moveHorizontal(1, false);
                case 'i' -> enterMode(EditorMode.INSERT);
                case ':' -> {
                    command.setLength(0);
                    command.append(':');
                    enterMode(EditorMode.COMMAND);
                }
                default -> {
                }
            }
            return;
        }

        switch (key.getKeyType()) {
            case ArrowLeft -> moveHorizontal(-1, false);
            case ArrowRight -> moveHorizontal(1, false);
            case ArrowUp -> moveVertical(-1);
            case ArrowDown -> moveVertical(1);
            default -> {
            }
        }
    }

    private void handleInsertKey(KeyStroke key) {
        switch (key.getKeyType()) {
            case Escape -> {
                enterMode(EditorMode.NORMAL);
                clampCursor(false);
            }
            case Enter -> {
                buffer.insertNewline(cursorRow, cursorColumn);
                cursorRow++;
                cursorColumn = 0;
            }
            case Backspace -> backspace();
            case Delete -> {
                if (cursorColumn < buffer.getLineLength(cursorRow)) {
                    buffer.deleteBefore(cursorRow, cursorColumn + 1);
                }
            }
            case ArrowLeft -> moveHorizontal(-1, true);
            case ArrowRight -> moveHorizontal(1, true);
            case ArrowUp -> moveVertical(-1);
            case ArrowDown -> moveVertical(1);
            case Character -> {
                Character character = key.getCharacter();
                if (character != null && !key.isCtrlDown() && !key.isAltDown()
                        && !Character.isISOControl(character)) {
                    buffer.insert(cursorRow, cursorColumn, character);
                    cursorColumn++;
                }
            }
            default -> {
            }
        }
    }

    private void handleCommandKey(KeyStroke key) {
        switch (key.getKeyType()) {
            case Escape -> {
                command.setLength(0);
                enterMode(EditorMode.NORMAL);
            }
            case Enter -> executeCommand();
            case Backspace -> {
                if (command.length() > 1) {
                    command.deleteCharAt(command.length() - 1);
                } else {
                    command.setLength(0);
                    enterMode(EditorMode.NORMAL);
                }
            }
            case Character -> {
                Character character = key.getCharacter();
                if (character != null && !key.isCtrlDown() && !key.isAltDown()
                        && !Character.isISOControl(character)) {
                    command.append(character);
                }
            }
            default -> {
            }
        }
    }

    private void executeCommand() {
        String enteredCommand = command.substring(1).trim();
        command.setLength(0);
        enterMode(EditorMode.NORMAL);

        int argumentStart = enteredCommand.indexOf(' ');
        String name = argumentStart < 0
                ? enteredCommand
                : enteredCommand.substring(0, argumentStart);
        String argument = argumentStart < 0
                ? ""
                : enteredCommand.substring(argumentStart + 1).trim();

        switch (name) {
            case "q" -> quitIfUnmodified(argument);
            case "q!" -> shouldQuit = true;
            case "w" -> save(argument, false);
            case "wq" -> save(argument, true);
            case "help" -> showHelp(argument);
            default -> statusMessage = "Unknown command: :" + enteredCommand;
        }
    }

    private void showHelp(String argument) {
        if (argument.isEmpty()) {
            helpVisible = true;
        } else {
            statusMessage = "Usage: :help";
        }
    }

    private void quitIfUnmodified(String argument) {
        if (!argument.isEmpty()) {
            statusMessage = "Unknown command: :q " + argument;
        } else if (isModified()) {
            statusMessage = "Unsaved changes (use :w or :q! to quit)";
        } else {
            shouldQuit = true;
        }
    }

    private void save(String argument, boolean quitAfterSave) {
        Path target = filePath;
        if (!argument.isEmpty()) {
            try {
                target = Path.of(argument);
            } catch (InvalidPathException e) {
                statusMessage = "Invalid file path: " + e.getInput();
                return;
            }
        }
        if (target == null) {
            statusMessage = "No file name; start with a file path or use :w <path>";
            return;
        }

        try {
            Path normalizedTarget = target.toAbsolutePath().normalize();
            FileIO.writeUtf8(normalizedTarget, buffer.getText());
            filePath = normalizedTarget;
            savedRevision = buffer.getRevision();
            statusMessage = "Wrote " + getFileName();
            if (quitAfterSave) {
                shouldQuit = true;
            }
        } catch (IOException e) {
            statusMessage = "Write failed: " + e.getMessage();
        }
    }

    private void backspace() {
        if (cursorColumn > 0) {
            buffer.deleteBefore(cursorRow, cursorColumn);
            cursorColumn--;
        } else if (cursorRow > 0) {
            cursorRow--;
            cursorColumn = buffer.getLineLength(cursorRow);
            buffer.joinWithPrevious(cursorRow + 1);
        }
    }

    private void moveHorizontal(int offset, boolean allowEndOfLine) {
        int nextColumn = cursorColumn + offset;
        int lineLength = buffer.getLineLength(cursorRow);
        int maximumColumn = allowEndOfLine || mode == EditorMode.INSERT
                ? lineLength
                : Math.max(0, lineLength - 1);
        cursorColumn = Math.max(0, Math.min(nextColumn, maximumColumn));
    }

    private void moveVertical(int offset) {
        cursorRow = Math.max(0, Math.min(cursorRow + offset, buffer.getLineCount() - 1));
        clampCursor(mode == EditorMode.INSERT);
    }

    private void clampCursor(boolean allowEndOfLine) {
        int lineLength = buffer.getLineLength(cursorRow);
        int maximumColumn = allowEndOfLine ? lineLength : Math.max(0, lineLength - 1);
        cursorColumn = Math.min(cursorColumn, maximumColumn);
    }

    private void enterMode(EditorMode newMode) {
        mode = newMode;
        statusMessage = "";
    }
}
