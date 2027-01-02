package com.aospro.jim.modes.insert;

import com.aospro.jim.core.Editor;
import com.aospro.jim.modes.ModeHandler;
import com.googlecode.lanterna.input.KeyStroke;
import com.googlecode.lanterna.input.KeyType;

public final class InsertModeHandler implements ModeHandler {
    @Override
    public void handle(Editor editor, KeyStroke key) {
        if (editor.isAutocompleteVisible()) {
            if (key.getKeyType() == KeyType.Escape) {
                editor.dismissAutocomplete();
                return;
            }
            if (key.getKeyType() == KeyType.ArrowUp) {
                editor.moveAutocompleteSelection(-1);
                return;
            }
            if (key.getKeyType() == KeyType.ArrowDown) {
                editor.moveAutocompleteSelection(1);
                return;
            }
            if (key.getKeyType() == KeyType.Enter) {
                editor.acceptAutocomplete();
                return;
            }
        }
        if (key.isCtrlDown() && (key.getCharacter() == null
                || key.getCharacter() == ' ')) {
            editor.openAutocomplete();
            return;
        }
        if (key.isCtrlDown() && key.getCharacter() == 'p') {
            editor.pasteSystemClipboard();
            return;
        }
        if (key.isCtrlDown() && key.getCharacter() == 'u') {
            editor.undo();
            return;
        }
        if (key.isCtrlDown() && key.getCharacter() == 'r') {
            editor.redo();
            return;
        }
        switch (key.getKeyType()) {
            case Escape -> {
                editor.enterMode(com.aospro.jim.modes.EditorMode.NORMAL);
                editor.clampCursor(false);
            }
            case Enter -> editor.insertNewline();
            case Backspace -> editor.backspace();
            case Delete -> editor.deleteAtCursor();
            case ArrowLeft -> editor.moveHorizontal(-1, true);
            case ArrowRight -> editor.moveHorizontal(1, true);
            case ArrowUp -> editor.moveVertical(-1);
            case ArrowDown -> editor.moveVertical(1);
            case Character -> {
                Character character = key.getCharacter();
                if (character != null && !key.isCtrlDown() && !key.isAltDown()
                        && !Character.isISOControl(character)) {
                    editor.insertCharacter(character);
                }
            }
            default -> {
            }
        }
    }
}
