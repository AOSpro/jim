package com.aospro.jim.core;

import com.aospro.jim.buffer.TextBuffer;
import com.aospro.jim.io.ClipboardRegisters;
import com.aospro.jim.io.CommandHistory;
import com.aospro.jim.io.JimConfig;
import com.aospro.jim.actions.ActionTargetParser;
import com.aospro.jim.actions.ClipboardAction;
import com.aospro.jim.actions.TextEditingActions;
import com.aospro.jim.actions.UndoRedoActions;
import com.aospro.jim.behaviors.FileBehavior;
import com.aospro.jim.behaviors.SearchBehavior;
import com.aospro.jim.behaviors.CursorBehavior;
import com.aospro.jim.behaviors.WorkspaceBehavior;
import com.aospro.jim.states.Snapshot;
import com.aospro.jim.states.UndoRedoState;
import com.aospro.jim.states.CommandState;
import com.aospro.jim.states.PaneState;
import com.aospro.jim.modes.EditorMode;
import com.aospro.jim.modes.normal.NormalModeHandler;
import com.aospro.jim.modes.insert.InsertModeHandler;
import com.aospro.jim.modes.command.CommandModeHandler;
import com.aospro.jim.modes.visual.VisualModeHandler;
import com.aospro.jim.modes.safe.SafeModeHandler;
import com.aospro.jim.targets.LineTarget;
import com.aospro.jim.targets.TargetRegistry;
import com.aospro.jim.targets.TextRange;
import com.aospro.jim.targets.CharSearchTarget;
import com.aospro.jim.targets.WordTarget;
import com.googlecode.lanterna.input.KeyStroke;
import com.googlecode.lanterna.input.KeyType;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.List;
import java.util.Objects;
import java.util.Properties;
import java.util.Optional;

public final class Editor {
    private static final int MAX_UNDO_STEPS = 1_000;

    private TextBuffer buffer = new TextBuffer();
    private final CommandState commandState = new CommandState();
    private UndoRedoState undoRedoState = new UndoRedoState(MAX_UNDO_STEPS);
    private final ActionTargetParser actionTargetParser = new ActionTargetParser();
    private final int commandTimeoutMillis;
    private final ClipboardRegisters clipboard;
    private final CommandHistory history;
    private final JimConfig config;
    private final PaneState paneState;
    private final boolean paneRoot;
    private final NormalModeHandler normalModeHandler = new NormalModeHandler();
    private final InsertModeHandler insertModeHandler = new InsertModeHandler();
    private final CommandModeHandler commandModeHandler = new CommandModeHandler();
    private final VisualModeHandler visualModeHandler = new VisualModeHandler();
    private final SafeModeHandler safeModeHandler = new SafeModeHandler();
    private final TargetRegistry targetRegistry = new TargetRegistry();
    private int visualStartRow;
    private int visualStartColumn;
    private int visualEndRow;
    private int visualEndColumn;
    private boolean visualTargetPending;
    private boolean visualBefore;
    private Character visualFindDirection;
    private Properties filetypeSettings = new Properties();
    private Path filePath;
    private String savedText = "";
    private String lastSearch = "";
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
    private List<String> helpLines = List.of();
    private boolean outputVisible;
    private List<String> outputLines = List.of();

    public Editor() {
        this(null, ClipboardRegisters.inMemory(), null);
    }

    public Editor(JimConfig config, ClipboardRegisters clipboard, CommandHistory history) {
        this(config, clipboard, history, null);
    }

    private Editor(
            JimConfig config,
            ClipboardRegisters clipboard,
            CommandHistory history,
            PaneState sharedPaneState) {
        this.config = config;
        this.commandTimeoutMillis = config == null ? 200 : config.getCommandTimeoutMillis();
        this.clipboard = Objects.requireNonNull(clipboard, "clipboard");
        this.history = history;
        paneRoot = sharedPaneState == null;
        paneState = paneRoot ? new PaneState() : sharedPaneState;
        paneState.add(this);
        normalModeHandler.setup(this);
        insertModeHandler.setup(this);
        commandModeHandler.setup(this);
    }

    public TextBuffer getBuffer() {
        return activePane().buffer;
    }

    public EditorMode getMode() {
        return activePane().mode;
    }

    public int getCursorRow() {
        return activePane().cursorRow;
    }

    public int getCursorColumn() {
        return activePane().cursorColumn;
    }

    public String getCommandLine() {
        return activePane().commandState.getText();
    }

    public String getStatusMessage() {
        return activePane().statusMessage;
    }

    public void setStatusMessage(String message) {
        activePane().statusMessage = Objects.requireNonNull(message, "message");
    }

    public String getFileName() {
        Editor active = activePane();
        return active.filePath == null ? "No Name" : active.filePath.getFileName().toString();
    }

    public boolean isModified() {
        Editor active = activePane();
        return !active.savedText.equals(active.buffer.getText());
    }

    public boolean shouldQuit() {
        return activePane().shouldQuit;
    }

    public boolean isHelpVisible() {
        return activePane().helpVisible;
    }

    public List<String> getHelpLines() {
        return activePane().helpLines;
    }

    public boolean isJavaFile() {
        Editor active = activePane();
        return active.filePath != null && "java".equals(JimConfig.extensionOf(active.filePath));
    }

    public boolean isSafeMode() {
        Editor active = activePane();
        if (active.filePath == null) {
            return false;
        }
        for (Path segment : active.filePath) {
            if ("defaults".equals(segment.toString())) {
                return true;
            }
        }
        return false;
    }

    public Character getPendingAction() {
        return activePane().actionTargetParser.getAction();
    }

    public boolean isAutocompleteVisible() {
        return activePane().autocompleteVisible;
    }

    public java.util.List<String> getAutocompleteCandidates() {
        return java.util.List.copyOf(activePane().autocompleteCandidates);
    }

    public int getAutocompleteIndex() {
        return activePane().autocompleteIndex;
    }

    public Properties getFiletypeSettings() {
        Properties activeSettings = activePane().filetypeSettings;
        Properties copy = new Properties();
        copy.putAll(activeSettings);
        return copy;
    }

    public Editor activePane() {
        return paneState.activePane();
    }

    public List<Editor> getPanes() {
        return paneState.panes();
    }

    public boolean isActivePane() {
        return paneState.activePane() == this;
    }

    public PaneState.Orientation getSplitOrientation() {
        return paneState.orientation();
    }

    public int getPaneCount() {
        return paneState.paneCount();
    }

    public void focusNextPane() {
        paneState.focusNext();
    }

    public boolean focusPane(PaneState.Direction direction) {
        return paneState.focus(direction);
    }

    public boolean resizeActivePane(PaneState.Direction direction) {
        return paneState.resizeActive(direction);
    }

    public double getPaneSize(int index) {
        return paneState.paneSize(index);
    }

    public Path getWorkingDirectory() {
        return paneState.workingDirectory();
    }

    public boolean isOutputVisible() {
        return activePane().outputVisible;
    }

    public List<String> getOutputLines() {
        return activePane().outputLines;
    }

    public PaneView toPaneView() {
        Properties settings = new Properties();
        settings.putAll(filetypeSettings);
        return new PaneView(
                this, buffer, mode, cursorRow, cursorColumn, filePath, savedText,
                statusMessage, actionTargetParser.getAction(), helpVisible, helpLines,
                commandState.getText(), commandState.getCursor(), settings,
                outputVisible, outputLines);
    }

    public record PaneView(
            Editor pane,
            TextBuffer buffer,
            EditorMode mode,
            int cursorRow,
            int cursorColumn,
            Path filePath,
            String savedText,
            String statusMessage,
            Character pendingAction,
            boolean helpVisible,
            List<String> helpLines,
            String commandLine,
            int commandCursor,
            Properties filetypeSettings,
            boolean outputVisible,
            List<String> outputLines) {
        public String fileName() {
            return filePath == null ? "No Name" : filePath.getFileName().toString();
        }

        public boolean isModified() {
            return !savedText.equals(buffer.getText());
        }

        public boolean isJavaFile() {
            return filePath != null && "java".equals(JimConfig.extensionOf(filePath));
        }

        public boolean isSafeMode() {
            if (filePath == null) {
                return false;
            }
            for (Path segment : filePath) {
                if ("defaults".equals(segment.toString())) {
                    return true;
                }
            }
            return false;
        }
    }

    public void openFile(Path path) throws IOException {
        if (paneRoot && activePane() != this) {
            activePane().openFile(path);
            return;
        }
        Path requestedPath = Objects.requireNonNull(path, "path");
        Path normalizedPath = requestedPath.isAbsolute()
                ? requestedPath.toAbsolutePath().normalize()
                : paneState.workingDirectory().resolve(requestedPath).toAbsolutePath().normalize();
        FileBehavior.OpenResult result = FileBehavior.open(normalizedPath, buffer, config);
        filePath = normalizedPath;
        filetypeSettings = result.filetypeSettings();
        savedText = buffer.getText();
        undoRedoState.clear();
        enterMode(isSafeMode() ? EditorMode.SAFE : EditorMode.NORMAL);
        actionTargetParser.discard();
        cursorRow = 0;
        cursorColumn = 0;
        statusMessage = result.statusMessage();
        synchronizeDocumentState();
    }

    public void handleKey(KeyStroke key) {
        activePane().handleKeyLocal(key);
    }

    private void handleKeyLocal(KeyStroke key) {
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
        if (outputVisible) {
            outputVisible = false;
            outputLines = List.of();
            return;
        }

        switch (mode) {
            case NORMAL -> normalModeHandler.handle(this, key);
            case INSERT -> insertModeHandler.handle(this, key);
            case COMMAND -> commandModeHandler.handle(this, key);
            case VISUAL -> visualModeHandler.handle(this, key);
            case SAFE -> safeModeHandler.handle(this, key);
        }
    }

    public void enterMode(EditorMode newMode) {
        boolean blockedInsert = isSafeMode() && newMode == EditorMode.INSERT;
        if (blockedInsert) {
            newMode = EditorMode.NORMAL;
        }
        mode = newMode;
        statusMessage = "";
        switch (newMode) {
            case NORMAL -> normalModeHandler.setup(this);
            case INSERT -> insertModeHandler.setup(this);
            case COMMAND -> commandModeHandler.setup(this);
            case VISUAL -> visualModeHandler.setup(this);
            case SAFE -> safeModeHandler.setup(this);
        }
        if (newMode == EditorMode.COMMAND) {
            commandState.moveCursor(0);
        }
        if (blockedInsert) {
            statusMessage = "Safe mode: editing is disabled";
        }
    }

    public void beginVisualSelection(boolean before) {
        visualStartRow = cursorRow;
        visualStartColumn = cursorColumn;
        visualEndRow = cursorRow;
        visualEndColumn = cursorColumn;
        visualBefore = before;
        visualTargetPending = true;
        visualFindDirection = null;
        enterMode(EditorMode.VISUAL);
    }

    public boolean isVisualTargetPending() {
        return activePane().visualTargetPending;
    }

    public void acceptVisualTarget(char targetKey) {
        if (visualFindDirection != null) {
            boolean forward = visualFindDirection == 'f';
            TextRange range = new CharSearchTarget(targetKey, forward)
                    .resolve(buffer, cursorRow, cursorColumn);
            visualFindDirection = null;
            visualTargetPending = false;
            TextBuffer.Position start = buffer.positionAt(range.startOffset());
            TextBuffer.Position end = buffer.positionAt(range.endOffset());
            visualStartRow = start.row();
            visualStartColumn = start.column();
            visualEndRow = end.row();
            visualEndColumn = end.column();
            return;
        }
        if (targetKey == 'f' || targetKey == 'F') {
            visualFindDirection = targetKey;
            return;
        }
        visualTargetPending = false;
        TextRange range;
        if (targetKey == 'l') {
            range = new LineTarget().resolve(buffer, cursorRow, cursorColumn);
            if (visualBefore) {
                range = new TextRange(buffer.offsetAt(cursorRow, 0),
                        buffer.offsetAt(cursorRow, cursorColumn));
            } else {
                range = new TextRange(buffer.offsetAt(cursorRow, cursorColumn),
                        range.endOffset());
            }
        } else if (targetKey == 'w') {
            range = new WordTarget().resolve(buffer, cursorRow, cursorColumn);
        } else {
            visualTargetPending = false;
            cancelVisualSelection();
            return;
        }
        TextBuffer.Position start = buffer.positionAt(range.startOffset());
        TextBuffer.Position end = buffer.positionAt(range.endOffset());
        visualStartRow = start.row();
        visualStartColumn = start.column();
        visualEndRow = end.row();
        visualEndColumn = end.column();
    }

    public TextRange getVisualSelectionRange() {
        int start = buffer.offsetAt(visualStartRow, visualStartColumn);
        int end = buffer.offsetAt(visualEndRow, visualEndColumn);
        return new TextRange(Math.min(start, end), Math.max(start, end));
    }

    public void cancelVisualSelection() {
        visualTargetPending = false;
        visualFindDirection = null;
        enterMode(EditorMode.NORMAL);
    }

    public void replaceVisualSelection(char replacement) {
        if (isSafeMode()) {
            statusMessage = "Safe mode: editing is disabled";
            cancelVisualSelection();
            return;
        }
        TextRange range = getVisualSelectionRange();
        if (range.isEmpty()) {
            cancelVisualSelection();
            return;
        }
        recordUndo();
        String text = buffer.getLogicalText();
        String selected = text.substring(range.startOffset(), range.endOffset());
        StringBuilder replacementText = new StringBuilder(selected.length());
        for (int index = 0; index < selected.length(); index++) {
            char character = selected.charAt(index);
            replacementText.append(character == '\n' || character == '\r'
                    ? character
                    : replacement);
        }
        buffer.setLogicalText(text.substring(0, range.startOffset())
                + replacementText + text.substring(range.endOffset()));
        clampCursor(false);
        cancelVisualSelection();
    }

    public void replaceCurrentCharacter(char replacement) {
        if (isSafeMode()) {
            statusMessage = "Safe mode: editing is disabled";
            cancelVisualSelection();
            return;
        }
        if (cursorColumn < buffer.getLineLength(cursorRow)) {
            recordUndo();
            int offset = buffer.offsetAt(cursorRow, cursorColumn);
            String text = buffer.getLogicalText();
            buffer.setLogicalText(text.substring(0, offset)
                    + replacement
                    + text.substring(offset + 1));
        }
        cancelVisualSelection();
    }

    public void deleteVisualSelection() {
        if (isSafeMode()) {
            statusMessage = "Safe mode: editing is disabled";
            cancelVisualSelection();
            return;
        }
        TextRange range = getVisualSelectionRange();
        if (!range.isEmpty()) {
            recordUndo();
            buffer.deleteRangeByOffset(range.startOffset(), range.endOffset());
        }
        clampCursor(false);
        cancelVisualSelection();
    }

    public void copyVisualSelection() {
        TextRange range = getVisualSelectionRange();
        if (!range.isEmpty()) {
            String value = buffer.getLogicalText()
                    .substring(range.startOffset(), range.endOffset());
            try {
                clipboard.setLatest(value);
                clipboard.setSystemClipboard(value);
                statusMessage = "Copied selection";
            } catch (IOException e) {
                statusMessage = "Clipboard save failed: " + e.getMessage();
            }
        }
        cancelVisualSelection();
    }

    public void setCursor(int row, int column) {
        CursorBehavior.Position position = CursorBehavior.clamp(buffer, row, column, mode == EditorMode.INSERT);
        cursorRow = position.row();
        cursorColumn = position.column();
    }

    public boolean isActionPending() {
        return actionTargetParser.isPending();
    }

    public void beginAction(char action) {
        actionTargetParser.begin(action, System.nanoTime(), commandTimeoutMillis);
    }

    public void acceptAction(char character) {
        actionTargetParser.accept(character, System.nanoTime())
                .ifPresent(this::executeActionTarget);
    }

    public void finishAction() {
        actionTargetParser.finishTarget().ifPresent(this::executeActionTarget);
    }

    public void discardAction() {
        actionTargetParser.discard();
    }

    public void startCommand(char prefix) {
        commandState.start(prefix);
        enterMode(EditorMode.COMMAND);
    }

    public void cancelCommand() {
        commandState.clear();
        enterMode(EditorMode.NORMAL);
    }

    public void appendCommand(char character) {
        commandState.append(character);
    }

    public void setCommandLine(String value) {
        commandState.set(value);
    }

    public int getCommandCursor() {
        return commandState.getCursor();
    }

    public void moveCommandCursor(int offset) {
        commandState.moveCursor(offset);
    }

    public void backspaceCommand() {
        if (!commandState.backspace()) {
            cancelCommand();
        }
    }

    public void deleteCommand() {
        commandState.deleteAtCursor();
    }

    public void findTypedSearch() {
        if (commandState.getPrefix() == '/') {
            String query = commandState.getRawText();
            if (!query.isEmpty()) {
                lastSearch = query;
                findMatch(true);
            }
        }
    }

    public CommandHistory getCommandHistory() {
        return history;
    }

    public void dismissAutocomplete() {
        autocompleteVisible = false;
    }

    public void moveAutocompleteSelection(int offset) {
        if (offset < 0) {
            autocompleteIndex = Math.max(0, autocompleteIndex - 1);
        } else {
            autocompleteIndex = Math.min(
                    Math.max(0, autocompleteCandidates.size() - 1),
                    autocompleteIndex + 1);
        }
    }

    public void insertNewline() {
        if (isSafeMode()) {
            statusMessage = "Safe mode: editing is disabled";
            return;
        }
        recordUndo();
        TextEditingActions.Result result =
                TextEditingActions.insertNewline(buffer, cursorRow, cursorColumn);
        cursorRow = result.row();
        cursorColumn = result.column();
    }

    public void deleteAtCursor() {
        if (isSafeMode()) {
            statusMessage = "Safe mode: editing is disabled";
            return;
        }
        if (cursorColumn < buffer.getLineLength(cursorRow)) {
            recordUndo();
            TextEditingActions.Result result =
                    TextEditingActions.deleteAtCursor(buffer, cursorRow, cursorColumn);
            cursorRow = result.row();
            cursorColumn = result.column();
        }
    }

    public void insertCharacter(char character) {
        if (isSafeMode()) {
            statusMessage = "Safe mode: editing is disabled";
            return;
        }
        recordUndo();
        TextEditingActions.Result result =
                TextEditingActions.insertCharacter(buffer, cursorRow, cursorColumn, character);
        cursorRow = result.row();
        cursorColumn = result.column();
    }

    public void insertText(String text) {
        if (isSafeMode()) {
            statusMessage = "Safe mode: editing is disabled";
            return;
        }
        if (text.isEmpty()) {
            return;
        }
        recordUndo();
        for (int index = 0; index < text.length(); index++) {
            char character = text.charAt(index);
            if (character == '\n') {
                TextEditingActions.Result result =
                        TextEditingActions.insertNewline(buffer, cursorRow, cursorColumn);
                cursorRow = result.row();
                cursorColumn = result.column();
            } else {
                TextEditingActions.Result result =
                        TextEditingActions.insertCharacter(buffer, cursorRow, cursorColumn, character);
                cursorRow = result.row();
                cursorColumn = result.column();
            }
        }
        clampCursor(false);
    }

    public void pasteSystemClipboard() {
        insertText(clipboard.get("+"));
    }

    public void pasteSystemClipboardToCommand() {
        appendCommandText(clipboard.get("+"));
    }

    public void pasteClipboardRegisterToCommand(String register) {
        appendCommandText(clipboard.get(register));
    }

    public void appendCommandText(String text) {
        for (int index = 0; index < text.length(); index++) {
            appendCommand(text.charAt(index));
        }
    }

    public void expirePendingAction(long nowNanos) {
        if (paneRoot && activePane() != this) {
            activePane().expirePendingAction(nowNanos);
            return;
        }
        Optional<ActionTargetParser.Command> completed = actionTargetParser.expire(nowNanos);
        completed.ifPresent(this::executeActionTarget);
    }

    public void splitPane(PaneState.Orientation orientation, String pathArgument) {
        paneState.setOrientation(orientation);
        Editor newPane = new Editor(config, clipboard, history, paneState);
        try {
            Path requestedPath = pathArgument.isBlank()
                    ? filePath
                    : WorkspaceBehavior.resolve(paneState.workingDirectory(), pathArgument);
            if (pathArgument.isBlank()
                    || (filePath != null && filePath.equals(requestedPath))) {
                newPane.buffer = buffer;
                newPane.undoRedoState = undoRedoState;
                newPane.filePath = filePath;
                newPane.savedText = savedText;
                newPane.filetypeSettings.putAll(filetypeSettings);
                newPane.cursorRow = cursorRow;
                newPane.cursorColumn = cursorColumn;
                newPane.statusMessage = "Split current buffer";
                newPane.enterMode(isSafeMode()
                        ? com.aospro.jim.modes.EditorMode.SAFE
                        : com.aospro.jim.modes.EditorMode.NORMAL);
            } else {
                newPane.openFile(requestedPath);
            }
        } catch (IOException | java.nio.file.InvalidPathException e) {
            paneState.remove(newPane);
            statusMessage = "Split failed: " + e.getMessage();
        }
    }

    public void executeCommand() {
        char commandPrefix = commandState.getPrefix();
        String rawCommand = commandState.getRawText();
        String enteredCommand = rawCommand.trim();
        commandState.clear();
        enterMode(EditorMode.NORMAL);
        IOException historyError = null;
        if (history != null && !rawCommand.trim().isEmpty()) {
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
        if (enteredCommand.startsWith("replace ")) {
            replace(enteredCommand.substring("replace ".length()));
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
            case "q!" -> quitForce();
            case "w" -> save(argument, false);
            case "wq" -> save(argument, true);
            case "help" -> showHelp(argument);
            case "search" -> search(argument);
            case "register" -> showRegisters(argument);
            case "pwd" -> {
                if (argument.isEmpty()) {
                    statusMessage = paneState.workingDirectory().toString();
                } else {
                    statusMessage = "Usage: :pwd";
                }
            }
            case "cd" -> {
                WorkspaceBehavior.Result result =
                        WorkspaceBehavior.changeDirectory(paneState.workingDirectory(), argument);
                paneState.setWorkingDirectory(result.workingDirectory());
                statusMessage = result.statusMessage();
            }
            case "mkdir" -> statusMessage = WorkspaceBehavior
                    .makeDirectory(paneState.workingDirectory(), argument).statusMessage();
            case "ls" -> {
                WorkspaceBehavior.Result result =
                        WorkspaceBehavior.list(paneState.workingDirectory(), argument);
                statusMessage = result.statusMessage();
                outputLines = result.output();
                outputVisible = !outputLines.isEmpty();
            }
            case "rm" -> statusMessage = WorkspaceBehavior
                    .removeFile(paneState.workingDirectory(), argument).statusMessage();
            case "vs" -> splitPane(PaneState.Orientation.VERTICAL, argument);
            case "hs" -> splitPane(PaneState.Orientation.HORIZONTAL, argument);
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
            helpLines = loadHelpLines();
            helpVisible = true;
        } else {
            statusMessage = "Usage: :help";
        }
    }

    private List<String> loadHelpLines() {
        try (InputStream resource = Editor.class.getResourceAsStream("/defaults/help.jim")) {
            if (resource != null) {
                return new java.util.ArrayList<>(
                        new String(resource.readAllBytes(), StandardCharsets.UTF_8)
                                .lines().toList());
            }
        } catch (IOException e) {
            statusMessage = "Could not load help: " + e.getMessage();
        }

        Path installedHelp = config == null
                ? null
                : config.getDirectory().resolve("defaults/help.jim");
        if (installedHelp != null && Files.exists(installedHelp)) {
            try {
                return Files.readAllLines(installedHelp, StandardCharsets.UTF_8);
            } catch (IOException e) {
                statusMessage = "Could not load help: " + e.getMessage();
            }
        }
        return List.of("JIM - Help", "Press any key to return");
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

    private void showRegisters(String argument) {
        java.util.List<String> registers = new java.util.ArrayList<>();
        if (argument.isEmpty()) {
            for (int index = 0; index <= 9; index++) {
                registers.add(index + ": " + clipboard.get(String.valueOf(index)));
            }
        } else if (argument.length() == 1 && argument.charAt(0) >= '0'
                && argument.charAt(0) <= '9') {
            registers.add(argument + ": " + clipboard.get(argument));
        } else {
            statusMessage = "Usage: :register [0-9]";
            return;
        }
        outputLines = List.copyOf(registers);
        outputVisible = true;
    }

    public void repeatSearch(boolean forward) {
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

    private void replace(String argument) {
        String[] parts = parseReplacementArgument(argument);
        if (parts.length < 2) {
            statusMessage = "Usage: :replace \"old\" \"new\" [all]";
            return;
        }
        boolean wholeBuffer = parts.length > 2 && parts[2].equals("all");
        substitute(wholeBuffer, "/" + parts[0] + "/" + parts[1] + (wholeBuffer ? "/g" : ""));
    }

    private String[] parseReplacementArgument(String argument) {
        java.util.List<String> values = new java.util.ArrayList<>();
        java.util.regex.Matcher matcher = java.util.regex.Pattern
                .compile("\\\"([^\\\"]*)\\\"|\\S+")
                .matcher(argument);
        while (matcher.find()) {
            values.add(matcher.group(1) != null ? matcher.group(1) : matcher.group());
        }
        return values.toArray(String[]::new);
    }

    private void substitute(boolean wholeBuffer, String expression) {
        if (isSafeMode()) {
            statusMessage = "Safe mode: editing is disabled";
            return;
        }
        SearchBehavior.SubstituteResult result = SearchBehavior.substitute(buffer, cursorRow, wholeBuffer, expression);
        statusMessage = result.statusMessage();
        if (result.changed()) {
            recordUndo();
            if (wholeBuffer) {
                buffer.setLogicalText(result.text());
            } else {
                buffer.setLogicalText(result.text());
            }
            clampCursor(false);
        }
    }

    private void quitIfUnmodified(String argument) {
        if (!argument.isEmpty()) {
            statusMessage = "Unknown command: :q " + argument;
        } else if (isModified()) {
            statusMessage = "Unsaved changes (use :w or :q! to quit)";
        } else {
            closePaneOrQuit();
        }
    }

    private void quitForce() {
        closePaneOrQuit();
    }

    private void closePaneOrQuit() {
        if (paneState.paneCount() > 1) {
            paneState.remove(this);
        } else {
            shouldQuit = true;
        }
    }

    private void save(String argument, boolean quitAfterSave) {
        if (isSafeMode()) {
            statusMessage = "Safe mode: saving is disabled";
            return;
        }
        FileBehavior.SaveResult result = FileBehavior.save(
                filePath, argument, buffer.getText(), quitAfterSave,
                paneState.workingDirectory());
        statusMessage = result.statusMessage();
        if (result.saved()) {
            filePath = result.filePath();
            savedText = buffer.getText();
            synchronizeDocumentState();
            if (result.quit()) {
                closePaneOrQuit();
            }
        }
    }

    private void synchronizeDocumentState() {
        Properties settings = new Properties();
        settings.putAll(filetypeSettings);
        for (Editor pane : paneState.panes()) {
            if (pane.buffer == buffer) {
                pane.filePath = filePath;
                pane.savedText = savedText;
                pane.filetypeSettings = new Properties();
                pane.filetypeSettings.putAll(settings);
            }
        }
    }

    public void backspace() {
        if (isSafeMode()) {
            statusMessage = "Safe mode: editing is disabled";
            return;
        }
        if (cursorColumn > 0 || cursorRow > 0) {
            recordUndo();
            TextEditingActions.Result result =
                    TextEditingActions.backspace(buffer, cursorRow, cursorColumn);
            cursorRow = result.row();
            cursorColumn = result.column();
        }
    }

    private void executeActionTarget(ActionTargetParser.Command command) {
        char action = Character.toLowerCase(command.action());
        if (isSafeMode() && (action == 'd' || action == 'x' || action == 'p')) {
            statusMessage = "Safe mode: editing is disabled";
            return;
        }
        if (action == 'p' || action == 'x' || action == 'd') {
            recordUndo();
        }
        ClipboardAction.Result result = ClipboardAction.execute(buffer, cursorRow, cursorColumn, clipboard,
                command);
        if (!result.changed() && (action == 'p' || action == 'x' || action == 'd')) {
            undoRedoState.discardLastUndo();
        }
        cursorRow = result.cursorRow();
        cursorColumn = result.cursorColumn();
        if (!result.statusMessage().isEmpty()) {
            statusMessage = result.statusMessage();
        }
        clampCursor(false);
    }

    private void recordUndo() {
        undoRedoState.record(new Snapshot(buffer.getText(), cursorRow, cursorColumn));
    }

    public void undo() {
        Optional<Snapshot> restored = UndoRedoActions.undo(
                undoRedoState, buffer.getText(), cursorRow, cursorColumn);
        if (restored.isEmpty()) {
            statusMessage = "Nothing to undo";
            return;
        }
        restore(restored.get());
    }

    public void undoAll() {
        while (undoRedoState.canUndo()) {
            undo();
        }
        statusMessage = "Undid all changes";
    }

    public void redoAll() {
        while (undoRedoState.canRedo()) {
            redo();
        }
        statusMessage = "Redid all changes";
    }

    public void redo() {
        Optional<Snapshot> restored = UndoRedoActions.redo(
                undoRedoState, buffer.getText(), cursorRow, cursorColumn);
        if (restored.isEmpty()) {
            statusMessage = "Nothing to redo";
            return;
        }
        restore(restored.get());
    }

    private void restore(Snapshot snapshot) {
        buffer.setText(snapshot.text());
        cursorRow = snapshot.cursorRow();
        cursorColumn = snapshot.cursorColumn();
        clampCursor(mode == EditorMode.INSERT);
        statusMessage = "";
    }

    public void openAutocomplete() {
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

    public void acceptAutocomplete() {
        if (isSafeMode()) {
            statusMessage = "Safe mode: editing is disabled";
            dismissAutocomplete();
            return;
        }
        if (autocompleteCandidates.isEmpty()) {
            autocompleteVisible = false;
            return;
        }
        String candidate = (String) autocompleteCandidates.toArray()[autocompleteIndex];
        recordUndo();
        int prefixStartColumn = cursorColumn - autocompletePrefix.length();
        int start = buffer.offsetAt(cursorRow, prefixStartColumn);
        int end = buffer.offsetAt(cursorRow, cursorColumn);
        String fullText = buffer.getLogicalText();
        buffer.setLogicalText(fullText.substring(0, start)
                + candidate + fullText.substring(end));
        TextBuffer.Position position = buffer.positionAt(start + candidate.length());
        cursorRow = position.row();
        cursorColumn = position.column();
        autocompleteVisible = false;
    }

    public void moveHorizontal(int offset, boolean allowEndOfLine) {
        CursorBehavior.Position position = CursorBehavior.moveHorizontal(
                buffer, cursorRow, cursorColumn, offset,
                allowEndOfLine || mode == EditorMode.INSERT);
        cursorRow = position.row();
        cursorColumn = position.column();
        updateVisualEndForMovement();
    }

    public void moveVertical(int offset) {
        CursorBehavior.Position position = CursorBehavior.moveVertical(
                buffer, cursorRow, cursorColumn, offset, mode == EditorMode.INSERT);
        cursorRow = position.row();
        cursorColumn = position.column();
        updateVisualEndForMovement();
    }

    public void moveWord(int direction) {
        CursorBehavior.Position position = CursorBehavior.moveWord(buffer, cursorRow, cursorColumn, direction);
        cursorRow = position.row();
        cursorColumn = position.column();
        updateVisualEndForMovement();
    }

    private void updateVisualEndForMovement() {
        if (mode == EditorMode.VISUAL) {
            visualEndRow = cursorRow;
            visualEndColumn = cursorColumn;
        }
    }

    public void jumpToCharacter(char sought, boolean forward) {
        CursorBehavior.PositionResult result = CursorBehavior.jumpToCharacter(
                buffer, cursorRow, cursorColumn, sought, forward);
        cursorRow = result.position().row();
        cursorColumn = result.position().column();
        if (!result.statusMessage().isEmpty()) {
            statusMessage = result.statusMessage();
        }
    }

    public void finishGoto(String digits) {
        CursorBehavior.PositionResult result = CursorBehavior.finishGoto(buffer, digits);
        cursorRow = result.position().row();
        cursorColumn = result.position().column();
        if (!result.statusMessage().isEmpty()) {
            statusMessage = result.statusMessage();
        }
    }

    public void finishGoto(String digits, boolean fromBottom) {
        if (!fromBottom) {
            finishGoto(digits);
            return;
        }
        if (digits.isEmpty()) {
            gotoLastLine();
            return;
        }
        try {
            int distance = Integer.parseInt(digits);
            int row = distance >= 1
                    ? buffer.getLineCount() - distance
                    : -1;
            if (row >= 0) {
                cursorRow = row;
                cursorColumn = 0;
            } else {
                statusMessage = "Line target out of range: " + digits;
                cursorRow = 0;
                cursorColumn = 0;
            }
        } catch (NumberFormatException e) {
            statusMessage = "Invalid line number";
        }
    }

    public void gotoLastLine() {
        CursorBehavior.Position position = CursorBehavior.gotoLastLine(buffer);
        cursorRow = position.row();
        cursorColumn = position.column();
    }

    public void clampCursor(boolean allowEndOfLine) {
        CursorBehavior.Position position = CursorBehavior.clamp(buffer, cursorRow, cursorColumn, allowEndOfLine);
        cursorRow = position.row();
        cursorColumn = position.column();
    }

}
