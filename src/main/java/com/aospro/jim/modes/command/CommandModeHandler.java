package com.aospro.jim.modes.command;

import com.aospro.jim.core.Editor;
import com.aospro.jim.modes.ModeHandler;
import com.googlecode.lanterna.input.KeyStroke;
import com.googlecode.lanterna.input.KeyType;

public final class CommandModeHandler implements ModeHandler {
    private int historyCursor = -1;
    private String historyDraft = "";
    private boolean registerPastePending;

    @Override
    public void setup(Editor editor) {
        historyCursor = -1;
        historyDraft = "";
        registerPastePending = false;
    }

    @Override
    public void handle(Editor editor, KeyStroke key) {
        if (key.getKeyType() == KeyType.ArrowUp) {
            navigateHistory(editor, -1);
            return;
        }
        if (key.getKeyType() == KeyType.ArrowDown) {
            navigateHistory(editor, 1);
            return;
        }
        if (key.getKeyType() == KeyType.ArrowLeft) {
            editor.moveCommandCursor(-1);
            return;
        }
        if (key.getKeyType() == KeyType.ArrowRight) {
            editor.moveCommandCursor(1);
            return;
        }
        if (key.isCtrlDown() && key.getCharacter() == 'p') {
            if (registerPastePending) {
                registerPastePending = false;
            }
            editor.pasteSystemClipboardToCommand();
            registerPastePending = true;
            return;
        }
        if (registerPastePending && key.getKeyType() == KeyType.Character
                && key.getCharacter() != null
                && Character.isDigit(key.getCharacter())) {
            editor.pasteClipboardRegisterToCommand(String.valueOf(key.getCharacter()));
            registerPastePending = false;
            return;
        }
        registerPastePending = false;
        switch (key.getKeyType()) {
            case Escape -> editor.cancelCommand();
            case Enter -> editor.executeCommand();
            case Backspace -> editor.backspaceCommand();
            case Delete -> editor.deleteCommand();
            case Character -> {
                Character character = key.getCharacter();
                if (character != null && !key.isCtrlDown() && !key.isAltDown()
                        && !Character.isISOControl(character)) {
                    editor.appendCommand(character);
                    if (editor.getCommandLine().startsWith("/")) {
                        editor.findTypedSearch();
                    }
                }
            }
            default -> {
            }
        }
    }

    private void navigateHistory(Editor editor, int direction) {
        var history = editor.getCommandHistory();
        if (history == null || history.entries().isEmpty()) {
            return;
        }
        var entries = history.entries();
        if (historyCursor < 0) {
            if (direction > 0) {
                return;
            }
            historyDraft = editor.getCommandLine().substring(1);
            historyCursor = entries.size();
        }
        historyCursor = Math.max(0, Math.min(entries.size(), historyCursor + direction));
        String value = historyCursor == entries.size()
                ? historyDraft
                : entries.get(historyCursor);
        editor.setCommandLine(value);
    }
}
