package com.aospro.jim.core;

import com.aospro.jim.buffer.TextBuffer;
import com.aospro.jim.io.ClipboardRegisters;
import com.aospro.jim.io.CommandHistory;
import com.aospro.jim.io.FileIO;
import com.aospro.jim.io.JimConfig;
import com.googlecode.lanterna.input.KeyStroke;
import com.googlecode.lanterna.input.KeyType;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Objects;
import java.util.Properties;
import java.util.Optional;

public final class Editor {
    private static final int MAX_UNDO_STEPS = 1_000;

    private final TextBuffer buffer = new TextBuffer();
    private final StringBuilder command = new StringBuilder();
    private final Deque<Snapshot> undoHistory = new ArrayDeque<>();
    private final Deque<Snapshot> redoHistory = new ArrayDeque<>();
    private final ActionTargetParser actionTargetParser = new ActionTargetParser();
    private final int commandTimeoutMillis;
    private final ClipboardRegisters clipboard;
    private final CommandHistory history;
    private final JimConfig config;
    private Properties filetypeSettings = new Properties();
    private Path filePath;
    private String savedText = "";
    private String lastSearch = "";
    private int historyCursor = -1;
    private String historyDraft = "";
    private boolean pendingGoto;
    private final StringBuilder gotoDigits = new StringBuilder();
    private Boolean pendingFindForward;
    private boolean autocompleteVisible;
    private final ArrayDeque<String> autocompleteCandidates = new ArrayDeque<>();
    private int autocompleteIndex;
    private String autocompletePrefix = "";
    private EditorMode mode = EditorMode.NORMAL;
    private String statusMessage = "";
    private int cursorRow;
    private int cursorColumn;
    private boolean shouldQuit;
    private boolean helpVisible;

    public Editor() {
        this(null, ClipboardRegisters.inMemory(), null);
    }

    public Editor(JimConfig config, ClipboardRegisters clipboard, CommandHistory history) {
        this.config = config;
        this.commandTimeoutMillis = config == null ? 200 : config.getCommandTimeoutMillis();
        this.clipboard = Objects.requireNonNull(clipboard, "clipboard");
        this.history = history;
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

    public void setStatusMessage(String message) {
        statusMessage = Objects.requireNonNull(message, "message");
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
        return filePath != null && "java".equals(JimConfig.extensionOf(filePath));
    }

    public Character getPendingAction() {
        return actionTargetParser.getAction();
    }

    public boolean isAutocompleteVisible() {
        return autocompleteVisible;
    }

    public java.util.List<String> getAutocompleteCandidates() {
        return java.util.List.copyOf(autocompleteCandidates);
    }

    public int getAutocompleteIndex() {
        return autocompleteIndex;
    }

    public Properties getFiletypeSettings() {
        Properties copy = new Properties();
        copy.putAll(filetypeSettings);
        return copy;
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
        Properties settings = config == null
                ? new Properties()
                : config.getFiletypeSettings(normalizedPath);
        buffer.setText(text);
        filePath = normalizedPath;
        filetypeSettings = settings;
        savedText = buffer.getText();
        undoHistory.clear();
        redoHistory.clear();
        actionTargetParser.discard();
        cursorRow = 0;
        cursorColumn = 0;
        statusMessage = exists
                ? "Opened " + getFileName()
                : "New file: " + getFileName();
    }

    public void handleKey(KeyStroke key) {
        Objects.requireNonNull(key, "key");
        expirePendingAction(System.nanoTime());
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

    public void expirePendingAction(long nowNanos) {
        Optional<ActionTargetParser.Command> completed = actionTargetParser.expire(nowNanos);
        completed.ifPresent(this::executeActionTarget);
    }

    private void handleNormalKey(KeyStroke key) {
        Character character = key.getCharacter();
        if (pendingFindForward != null) {
            if (key.getKeyType() == KeyType.Character && character != null) {
                jumpToCharacter(character, pendingFindForward);
            }
            pendingFindForward = null;
            return;
        }
        if (actionTargetParser.isPending()) {
            if (key.getKeyType() == KeyType.Character && character != null
                    && !key.isCtrlDown() && !key.isAltDown()) {
                actionTargetParser.accept(character, System.nanoTime())
                        .ifPresent(this::executeActionTarget);
            } else if (key.getKeyType() == KeyType.Enter) {
                actionTargetParser.finishTarget().ifPresent(this::executeActionTarget);
            } else {
                actionTargetParser.discard();
            }
            return;
        }
        if (pendingGoto) {
            if (key.getKeyType() == KeyType.Character && character != null
                    && character >= '0' && character <= '9') {
                gotoDigits.append(character);
            } else if (key.getKeyType() == KeyType.Character && character != null
                    && character == 'g') {
                pendingGoto = false;
                gotoDigits.setLength(0);
                cursorRow = 0;
                cursorColumn = 0;
            } else if (key.getKeyType() == KeyType.Enter
                    || (key.getKeyType() == KeyType.Character && character != null
                    && !character.equals('g'))) {
                finishGoto();
            } else if (key.getKeyType() == KeyType.Escape) {
                pendingGoto = false;
                gotoDigits.setLength(0);
            }
            return;
        }

        if (key.getKeyType() == KeyType.Character && character != null) {
            if (key.isCtrlDown() || key.isAltDown()) {
                return;
            }
            switch (character) {
                case 'i' -> enterMode(EditorMode.INSERT);
                case '/' -> {
                    command.setLength(0);
                    command.append('/');
                    resetHistoryNavigation();
                    enterMode(EditorMode.COMMAND);
                }
                case ':' -> {
                    command.setLength(0);
                    command.append(':');
                    resetHistoryNavigation();
                    enterMode(EditorMode.COMMAND);
                }
                case 'u' -> undo();
                case 'r' -> redo();
                case 'n' -> repeatSearch(true);
                case 'N' -> repeatSearch(false);
                case 'w' -> moveWord(1);
                case 'W' -> moveWord(-1);
                case 'l' -> moveVertical(1);
                case 'L' -> moveVertical(-1);
                case 'f' -> beginFind(true);
                case 'F' -> beginFind(false);
                case 'g' -> beginGoto();
                case 'G' -> gotoLastLine();
                case 'd', 'D', 'c', 'C', 'x', 'X', 'p', 'P' -> actionTargetParser.begin(
                        character, System.nanoTime(), commandTimeoutMillis);
                default -> {
                }
            }
            return;
        }

        switch (key.getKeyType()) {
            // TODO: Normal-mode Enter behavior is reserved for a future release.
            case ArrowLeft -> moveHorizontal(-1, false);
            case ArrowRight -> moveHorizontal(1, false);
            case ArrowUp -> moveVertical(-1);
            case ArrowDown -> moveVertical(1);
            default -> {
            }
        }
    }

    private void handleInsertKey(KeyStroke key) {
        if (autocompleteVisible) {
            if (key.getKeyType() == KeyType.Escape) {
                autocompleteVisible = false;
                return;
            }
            if (key.getKeyType() == KeyType.ArrowUp) {
                autocompleteIndex = Math.max(0, autocompleteIndex - 1);
                return;
            }
            if (key.getKeyType() == KeyType.ArrowDown) {
                autocompleteIndex = Math.min(
                        Math.max(0, autocompleteCandidates.size() - 1),
                        autocompleteIndex + 1);
                return;
            }
            if (key.getKeyType() == KeyType.Enter) {
                acceptAutocomplete();
                return;
            }
        }
        if (key.isCtrlDown() && (key.getCharacter() == null
                || key.getCharacter() == ' ')) {
            openAutocomplete();
            return;
        }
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
        if (key.getKeyType() == KeyType.ArrowUp) {
            navigateHistory(-1);
            return;
        }
        if (key.getKeyType() == KeyType.ArrowDown) {
            navigateHistory(1);
            return;
        }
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
                    if (command.charAt(0) == '/') {
                        String query = command.substring(1);
                        if (!query.isEmpty()) {
                            lastSearch = query;
                            findMatch(true);
                        }
                    }
                }
            }
            default -> {
            }
        }
    }

    private void resetHistoryNavigation() {
        historyCursor = -1;
        historyDraft = "";
    }

    private void navigateHistory(int direction) {
        if (history == null || history.entries().isEmpty()) {
            return;
        }
        var entries = history.entries();
        if (historyCursor < 0) {
            if (direction > 0) {
                return;
            }
            historyDraft = command.substring(1);
            historyCursor = entries.size();
        }
        historyCursor = Math.max(0, Math.min(entries.size(), historyCursor + direction));
        String value = historyCursor == entries.size()
                ? historyDraft
                : entries.get(historyCursor);
        command.setLength(1);
        command.append(value);
    }

    private void executeCommand() {
        char commandPrefix = command.isEmpty() ? ':' : command.charAt(0);
        String rawCommand = command.length() > 1 ? command.substring(1) : "";
        String enteredCommand = rawCommand.trim();
        command.setLength(0);
        enterMode(EditorMode.NORMAL);
        resetHistoryNavigation();
        IOException historyError = null;
        if (history != null) {
            try {
                history.append(rawCommand);
            } catch (IOException e) {
                historyError = e;
            }
        }
        if (commandPrefix == '/') {
            String query = rawCommand;
            if (!query.isEmpty()) {
                lastSearch = query;
                if (!findMatch(true)) {
                    statusMessage = "Pattern not found: " + query;
                }
            }
            reportHistoryError(historyError);
            return;
        }

        if (enteredCommand.startsWith("s/")) {
            substitute(false, enteredCommand.substring(1));
            reportHistoryError(historyError);
            return;
        }
        if (enteredCommand.startsWith("%s/")) {
            substitute(true, enteredCommand.substring(2));
            reportHistoryError(historyError);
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
        reportHistoryError(historyError);
    }

    private void reportHistoryError(IOException error) {
        if (error != null) {
            statusMessage = "History write failed: " + error.getMessage();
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

    private void executeActionTarget(ActionTargetParser.Command command) {
        String target = command.target();
        int targetRow = cursorRow;
        if (target.startsWith("g")) {
            try {
                targetRow = Integer.parseInt(target.substring(1)) - 1;
            } catch (NumberFormatException e) {
                return;
            }
            if (targetRow < 0 || targetRow >= buffer.getLineCount()) {
                statusMessage = "Line target out of range: " + target;
                return;
            }
        }

        Range range = rangeFor(command);
        char action = Character.toLowerCase(command.action());
        if (action == 'p') {
            pasteAt(command, targetRow, range);
            return;
        }
        if (range == null) {
            return;
        }
        String value = buffer.getLogicalText().substring(range.start(), range.end());
        if (action == 'c' || action == 'x') {
            writeClipboard(command.register(), value);
        }
        if (action == 'x' || action == 'd') {
            deleteRange(range.start(), range.end());
        }
    }

    private void writeClipboard(String register, String value) {
        try {
            boolean systemAvailable;
            if ("+".equals(register)) {
                clipboard.setLatest(value);
                systemAvailable = clipboard.setSystemClipboard(value);
            } else {
                clipboard.saveRegister(register, value);
                systemAvailable = true;
            }
            if (!systemAvailable) {
                statusMessage = "Copied to register " + register + "; system clipboard unavailable";
            }
        } catch (IOException e) {
            statusMessage = "Clipboard save failed: " + e.getMessage();
        }
    }

    private void pasteAt(ActionTargetParser.Command command, int targetRow, Range ignored) {
        String register = command.register();
        String value = clipboard.get(register);
        if (value.isEmpty() && "+".equals(register)) {
            value = clipboard.get("0");
        }
        if (value.isEmpty()) {
            return;
        }
        String target = command.target();
        int offset;
        if (target.startsWith("g")) {
            offset = buffer.offsetAt(targetRow, 0);
        } else if (target.equals("l")) {
            if (command.before()) {
                offset = buffer.offsetAt(cursorRow, 0);
            } else {
                if (cursorRow + 1 < buffer.getLineCount()) {
                    offset = buffer.offsetAt(cursorRow + 1, 0);
                } else {
                    offset = buffer.getLogicalText().length();
                    if (!value.endsWith("\n") && offset > 0) {
                        value = "\n" + value;
                    }
                }
            }
        } else if (target.equals("w") || target.equals("W")) {
            int column = command.before()
                    ? previousWordStart(cursorRow, cursorColumn)
                    : nextWordStart(cursorRow, cursorColumn);
            offset = buffer.offsetAt(cursorRow, column);
        } else {
            offset = buffer.offsetAt(cursorRow, cursorColumn);
        }
        String fullText = buffer.getLogicalText();
        recordUndo();
        buffer.setLogicalText(fullText.substring(0, offset) + value + fullText.substring(offset));
        TextBuffer.Position position = buffer.positionAt(offset + value.length());
        cursorRow = position.row();
        cursorColumn = position.column();
        clampCursor(false);
    }

    private Range rangeFor(ActionTargetParser.Command command) {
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
                statusMessage = "Line target out of range: " + target;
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
            int startColumn;
            int endColumn;
            if (command.before()) {
                startColumn = previousWordStart(cursorRow, cursorColumn);
                endColumn = cursorColumn;
            } else {
                startColumn = cursorColumn;
                endColumn = nextWordEnd(cursorRow, cursorColumn);
            }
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

    private record Range(int start, int end) {
    }

    private void deleteTargetLine(int row, int contentStart, int contentEnd) {
        int start = contentStart;
        int end = contentEnd;
        if (row + 1 < buffer.getLineCount()) {
            end++;
        } else if (row > 0) {
            start = buffer.offsetAt(row - 1, buffer.getLineLength(row - 1));
        }
        deleteRange(start, end);
    }

    private void deleteRange(int start, int end) {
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

    private void openAutocomplete() {
        String line = buffer.getLine(cursorRow);
        int start = cursorColumn;
        while (start > 0 && !Character.isWhitespace(line.charAt(start - 1))
                && (Character.isLetterOrDigit(line.charAt(start - 1))
                || line.charAt(start - 1) == '_')) {
            start--;
        }
        autocompletePrefix = line.substring(start, cursorColumn);
        autocompleteCandidates.clear();
        java.util.LinkedHashSet<String> unique = new java.util.LinkedHashSet<>();
        for (String tokenLine : buffer.getLogicalText().split("\\s+", -1)) {
            String token = tokenLine.replaceAll("[^\\p{L}\\p{N}_]", "");
            if (!token.isEmpty() && token.startsWith(autocompletePrefix)
                    && !token.equals(autocompletePrefix)) {
                unique.add(token);
            }
        }
        autocompleteCandidates.addAll(unique);
        autocompleteIndex = 0;
        autocompleteVisible = !autocompleteCandidates.isEmpty();
    }

    private void acceptAutocomplete() {
        if (autocompleteCandidates.isEmpty()) {
            autocompleteVisible = false;
            return;
        }
        String candidate = (String) autocompleteCandidates.toArray()[autocompleteIndex];
        recordUndo();
        for (int index = 0; index < autocompletePrefix.length(); index++) {
            backspace();
        }
        for (char character : candidate.toCharArray()) {
            buffer.insert(cursorRow, cursorColumn, character);
            cursorColumn++;
        }
        autocompleteVisible = false;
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

    private void moveWord(int direction) {
        if (direction > 0) {
            cursorColumn = nextWordStart(cursorRow, cursorColumn);
        } else {
            cursorColumn = previousWordStart(cursorRow, cursorColumn);
        }
        clampCursor(false);
    }

    private int nextWordStart(int row, int column) {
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

    private int nextWordEnd(int row, int column) {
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

    private int previousWordStart(int row, int column) {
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

    private static boolean isWordCharacter(char character) {
        return Character.isLetterOrDigit(character) || character == '_';
    }

    private void beginFind(boolean forward) {
        pendingFindForward = forward;
    }

    private void jumpToCharacter(char sought, boolean forward) {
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
        if (found >= 0) {
            cursorColumn = found;
        } else {
            statusMessage = "Character not found: " + sought;
        }
    }

    private void beginGoto() {
        pendingGoto = true;
        gotoDigits.setLength(0);
    }

    private void finishGoto() {
        if (gotoDigits.length() > 0) {
            try {
                int line = Integer.parseInt(gotoDigits.toString());
                if (line >= 1 && line <= buffer.getLineCount()) {
                    cursorRow = line - 1;
                    cursorColumn = 0;
                } else {
                    statusMessage = "Line target out of range: " + gotoDigits;
                }
            } catch (NumberFormatException e) {
                statusMessage = "Invalid line number";
            }
        } else {
            cursorRow = 0;
            cursorColumn = 0;
        }
        pendingGoto = false;
        gotoDigits.setLength(0);
    }

    private void gotoLastLine() {
        cursorRow = buffer.getLineCount() - 1;
        cursorColumn = 0;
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
