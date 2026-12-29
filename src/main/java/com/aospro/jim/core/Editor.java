package com.aospro.jim.core;

import com.aospro.jim.buffer.TextBuffer;
import com.aospro.jim.io.FileIO;
import com.googlecode.lanterna.input.KeyStroke;
import com.googlecode.lanterna.input.KeyType;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Objects;

public final class Editor {
    private static final int MAX_UNDO_STEPS = 1_000;

    private final TextBuffer buffer = new TextBuffer();
    private final StringBuilder command = new StringBuilder();
    private final Deque<Snapshot> undoHistory = new ArrayDeque<>();
    private final Deque<Snapshot> redoHistory = new ArrayDeque<>();
    private final KeyBindings keyBindings;
    private Path filePath;
    private String savedText = "";
    private String lastSearch = "";
    private String pendingOperator = "";
    private EditorMode mode = EditorMode.NORMAL;
    private String statusMessage = "";
    private int cursorRow;
    private int cursorColumn;
    private boolean shouldQuit;
    private boolean helpVisible;

    public Editor() {
        this(new KeyBindings());
    }

    public Editor(KeyBindings keyBindings) {
        this.keyBindings = Objects.requireNonNull(keyBindings, "keyBindings");
    }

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
        return !savedText.equals(buffer.getText());
    }

    public boolean shouldQuit() {
        return shouldQuit;
    }

    public boolean isHelpVisible() {
        return helpVisible;
    }

    public boolean isJavaFile() {
        return filePath != null && filePath.getFileName().toString().endsWith(".java");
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
        savedText = buffer.getText();
        undoHistory.clear();
        redoHistory.clear();
        pendingOperator = "";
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
        if (key.isCtrlDown() && key.getCharacter() != null
                && Character.toLowerCase(key.getCharacter()) == 'r') {
            redo();
            return;
        }

        Character character = key.getCharacter();
        if (pendingOperator.equals("d")) {
            applyDeleteOperator(key);
            return;
        }
        if (pendingOperator.equals("g")) {
            pendingOperator = "";
            if (character != null && character == 'g') {
                cursorRow = 0;
                cursorColumn = 0;
            } else {
                statusMessage = "Unknown motion after g";
            }
            return;
        }

        if (key.getKeyType() == KeyType.Character && character != null) {
            KeyBindings.Action action = keyBindings.actionFor(character);
            if (action != null) {
                applyNormalAction(action);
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

    private void applyNormalAction(KeyBindings.Action action) {
        switch (action) {
            case LEFT -> moveHorizontal(-1, false);
            case DOWN -> moveVertical(1);
            case UP -> moveVertical(-1);
            case RIGHT -> moveHorizontal(1, false);
            case INSERT -> enterMode(EditorMode.INSERT);
            case COMMAND -> {
                command.setLength(0);
                command.append(':');
                enterMode(EditorMode.COMMAND);
            }
            case UNDO -> undo();
            case REDO -> redo();
            case DELETE_CHARACTER -> deleteCharacter();
            case LINE_START -> cursorColumn = 0;
            case LINE_END -> cursorColumn = Math.max(0, buffer.getLineLength(cursorRow) - 1);
            case NEXT_WORD -> moveWord(1, false);
            case PREVIOUS_WORD -> moveWord(-1, false);
            case END_WORD -> moveWord(1, true);
            case DELETE_OPERATOR -> pendingOperator = "d";
            case G_PREFIX -> pendingOperator = "g";
            case LAST_LINE -> {
                cursorRow = buffer.getLineCount() - 1;
                cursorColumn = 0;
            }
            case NEXT_MATCH -> repeatSearch(true);
            case PREVIOUS_MATCH -> repeatSearch(false);
        }
    }

    private void handleInsertKey(KeyStroke key) {
        switch (key.getKeyType()) {
            case Escape -> {
                enterMode(EditorMode.NORMAL);
                clampCursor(false);
            }
            case Enter -> {
                recordUndo();
                buffer.insertNewline(cursorRow, cursorColumn);
                cursorRow++;
                cursorColumn = 0;
            }
            case Backspace -> backspace();
            case Delete -> {
                if (cursorColumn < buffer.getLineLength(cursorRow)) {
                    recordUndo();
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
                    recordUndo();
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

        if (enteredCommand.startsWith("s/")) {
            substitute(false, enteredCommand.substring(1));
            return;
        }
        if (enteredCommand.startsWith("%s/")) {
            substitute(true, enteredCommand.substring(2));
            return;
        }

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
            case "search" -> search(argument);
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

    private void search(String query) {
        if (query.isEmpty()) {
            statusMessage = "Usage: :search <text>";
        } else {
            lastSearch = query;
            if (!findMatch(true)) {
                statusMessage = "Pattern not found: " + query;
            }
        }
    }

    private void repeatSearch(boolean forward) {
        if (lastSearch.isEmpty()) {
            statusMessage = "No previous search";
        } else if (!findMatch(forward)) {
            statusMessage = "Pattern not found: " + lastSearch;
        }
    }

    private boolean findMatch(boolean forward) {
        String value = buffer.getLogicalText();
        int cursor = buffer.offsetAt(cursorRow, cursorColumn);
        int match;
        if (forward) {
            match = value.indexOf(lastSearch, Math.min(value.length(), cursor + 1));
            if (match < 0) {
                match = value.indexOf(lastSearch);
            }
        } else {
            match = value.lastIndexOf(lastSearch, Math.max(0, cursor - 1));
            if (match < 0) {
                match = value.lastIndexOf(lastSearch);
            }
        }
        if (match < 0) {
            return false;
        }
        TextBuffer.Position position = buffer.positionAt(match);
        cursorRow = position.row();
        cursorColumn = position.column();
        clampCursor(false);
        statusMessage = "Found: " + lastSearch;
        return true;
    }

    private void substitute(boolean wholeBuffer, String expression) {
        if (!expression.startsWith("/")) {
            statusMessage = "Usage: :s/old/new/[g] or :%s/old/new/[g]";
            return;
        }
        int separator = expression.indexOf('/', 1);
        int end = separator < 0 ? -1 : expression.indexOf('/', separator + 1);
        String oldText = separator < 0 ? "" : expression.substring(1, separator);
        String newText = separator < 0 ? ""
                : expression.substring(separator + 1, end < 0 ? expression.length() : end);
        String flags = end < 0 ? "" : expression.substring(end + 1);
        if (separator < 0 || oldText.isEmpty()
                || (!flags.isEmpty() && !flags.equals("g"))) {
            statusMessage = "Usage: :s/old/new/[g] or :%s/old/new/[g]";
            return;
        }

        String original;
        String updated;
        if (wholeBuffer) {
            original = buffer.getLogicalText();
        } else {
            original = buffer.getLine(cursorRow);
        }
        if (flags.equals("g")) {
            updated = original.replace(oldText, newText);
        } else {
            int match = original.indexOf(oldText);
            updated = match < 0
                    ? original
                    : original.substring(0, match) + newText
                    + original.substring(match + oldText.length());
        }
        if (original.equals(updated)) {
            statusMessage = "Pattern not found: " + oldText;
            return;
        }

        recordUndo();
        if (wholeBuffer) {
            buffer.setLogicalText(updated);
        } else {
            String fullText = buffer.getLogicalText();
            int start = buffer.offsetAt(cursorRow, 0);
            int endOffset = start + original.length();
            buffer.setLogicalText(fullText.substring(0, start) + updated
                    + fullText.substring(endOffset));
        }
        clampCursor(false);
        statusMessage = "Substituted " + oldText;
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
            savedText = buffer.getText();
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
            recordUndo();
            buffer.deleteBefore(cursorRow, cursorColumn);
            cursorColumn--;
        } else if (cursorRow > 0) {
            recordUndo();
            cursorRow--;
            cursorColumn = buffer.getLineLength(cursorRow);
            buffer.joinWithPrevious(cursorRow + 1);
        }
    }

    private void deleteCharacter() {
        if (cursorColumn < buffer.getLineLength(cursorRow)) {
            recordUndo();
            buffer.deleteBefore(cursorRow, cursorColumn + 1);
            clampCursor(false);
        }
    }

    private void applyDeleteOperator(KeyStroke key) {
        pendingOperator = "";
        Character character = key.getCharacter();
        if (character == null) {
            statusMessage = "Unknown delete motion";
            return;
        }
        if (character == 'd') {
            deleteLine();
            return;
        }

        int start = buffer.offsetAt(cursorRow, cursorColumn);
        int end;
        switch (character) {
            case 'w' -> end = nextWordOffset(start);
            case 'e' -> end = endWordOffset(start) + 1;
            case '$' -> end = cursorRow + 1 < buffer.getLineCount()
                    ? buffer.offsetAt(cursorRow + 1, 0)
                    : buffer.offsetAt(cursorRow, buffer.getLineLength(cursorRow));
            case '0' -> {
                start = buffer.offsetAt(cursorRow, 0);
                end = buffer.offsetAt(cursorRow, cursorColumn);
            }
            default -> {
                statusMessage = "Unknown delete motion: d" + character;
                return;
            }
        }
        if (end > start) {
            recordUndo();
            buffer.deleteRangeByOffset(start, end);
            TextBuffer.Position position = buffer.positionAt(start);
            cursorRow = position.row();
            cursorColumn = position.column();
            clampCursor(false);
        }
    }

    private void deleteLine() {
        int lineLength = buffer.getLineLength(cursorRow);
        int start;
        int end;
        if (cursorRow + 1 < buffer.getLineCount()) {
            start = buffer.offsetAt(cursorRow, 0);
            end = buffer.offsetAt(cursorRow + 1, 0);
        } else if (cursorRow > 0) {
            start = buffer.offsetAt(cursorRow - 1, buffer.getLineLength(cursorRow - 1));
            end = buffer.offsetAt(cursorRow, lineLength);
        } else {
            start = 0;
            end = lineLength;
        }
        if (start == end) {
            return;
        }
        recordUndo();
        buffer.deleteRangeByOffset(start, end);
        TextBuffer.Position position = buffer.positionAt(start);
        cursorRow = position.row();
        cursorColumn = position.column();
        clampCursor(false);
    }

    private void moveWord(int direction, boolean toEnd) {
        int offset = buffer.offsetAt(cursorRow, cursorColumn);
        int target = direction > 0
                ? (toEnd ? endWordOffset(offset) : nextWordOffset(offset))
                : previousWordOffset(offset);
        TextBuffer.Position position = buffer.positionAt(target);
        cursorRow = position.row();
        cursorColumn = position.column();
        clampCursor(false);
    }

    private int nextWordOffset(int offset) {
        String value = buffer.getLogicalText();
        int index = Math.min(offset, value.length());
        if (index < value.length() && isWordCharacter(value.charAt(index))) {
            while (index < value.length() && isWordCharacter(value.charAt(index))) {
                index++;
            }
        }
        while (index < value.length() && !isWordCharacter(value.charAt(index))) {
            index++;
        }
        return index;
    }

    private int previousWordOffset(int offset) {
        String value = buffer.getLogicalText();
        int index = Math.min(offset, value.length());
        if (index > 0) {
            index--;
        }
        while (index > 0 && !isWordCharacter(value.charAt(index))) {
            index--;
        }
        while (index > 0 && isWordCharacter(value.charAt(index - 1))) {
            index--;
        }
        return index;
    }

    private int endWordOffset(int offset) {
        String value = buffer.getLogicalText();
        int index = Math.min(offset, value.length());
        while (index < value.length() && !isWordCharacter(value.charAt(index))) {
            index++;
        }
        while (index + 1 < value.length() && isWordCharacter(value.charAt(index + 1))) {
            index++;
        }
        return index;
    }

    private static boolean isWordCharacter(char character) {
        return Character.isLetterOrDigit(character) || character == '_';
    }

    private void recordUndo() {
        undoHistory.addLast(new Snapshot(buffer.getText(), cursorRow, cursorColumn));
        if (undoHistory.size() > MAX_UNDO_STEPS) {
            undoHistory.removeFirst();
        }
        redoHistory.clear();
    }

    private void undo() {
        if (undoHistory.isEmpty()) {
            statusMessage = "Nothing to undo";
            return;
        }
        redoHistory.addLast(new Snapshot(buffer.getText(), cursorRow, cursorColumn));
        restore(undoHistory.removeLast());
    }

    private void redo() {
        if (redoHistory.isEmpty()) {
            statusMessage = "Nothing to redo";
            return;
        }
        undoHistory.addLast(new Snapshot(buffer.getText(), cursorRow, cursorColumn));
        restore(redoHistory.removeLast());
    }

    private void restore(Snapshot snapshot) {
        buffer.setText(snapshot.text());
        cursorRow = snapshot.cursorRow();
        cursorColumn = snapshot.cursorColumn();
        clampCursor(mode == EditorMode.INSERT);
        statusMessage = "";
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

    private record Snapshot(String text, int cursorRow, int cursorColumn) {
    }
}
