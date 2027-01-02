package com.aospro.jim.modes.safe;

import com.aospro.jim.core.Editor;
import com.aospro.jim.modes.ModeHandler;
import com.aospro.jim.states.PaneState;
import com.googlecode.lanterna.input.KeyStroke;
import com.googlecode.lanterna.input.KeyType;

public final class SafeModeHandler implements ModeHandler {
    private boolean pendingFindForward;
    private boolean findPending;

    @Override
    public void setup(Editor editor) {
        pendingFindForward = false;
        findPending = false;
    }

    @Override
    public void handle(Editor editor, KeyStroke key) {
        PaneState.Direction direction = directionFor(key.getKeyType());
        if (direction != null && key.isCtrlDown()) {
            editor.focusPane(direction);
            return;
        }
        if (direction != null && key.isShiftDown()) {
            editor.resizeActivePane(direction);
            return;
        }

        Character character = key.getCharacter();
        if (findPending) {
            if (key.getKeyType() == KeyType.Character && character != null) {
                editor.jumpToCharacter(character, pendingFindForward);
            }
            findPending = false;
            return;
        }

        switch (key.getKeyType()) {
            case ArrowLeft -> editor.moveHorizontal(-1, true);
            case ArrowRight -> editor.moveHorizontal(1, true);
            case ArrowUp -> editor.moveVertical(-1);
            case ArrowDown -> editor.moveVertical(1);
            case Character -> handleCharacter(editor, character, key);
            default -> {
            }
        }
    }

    private void handleCharacter(Editor editor, Character character, KeyStroke key) {
        if (character == null || key.isCtrlDown() || key.isAltDown()) {
            if (key.isCtrlDown() && character != null && character == 'w') {
                editor.focusNextPane();
            }
            return;
        }
        switch (character) {
            case ':', '/' -> editor.startCommand(character);
            case 'w' -> editor.moveWord(1);
            case 'W' -> editor.moveWord(-1);
            case 'l' -> editor.moveVertical(1);
            case 'L' -> editor.moveVertical(-1);
            case 'f' -> {
                pendingFindForward = true;
                findPending = true;
            }
            case 'F' -> {
                pendingFindForward = false;
                findPending = true;
            }
            case 'n' -> editor.repeatSearch(true);
            case 'N' -> editor.repeatSearch(false);
            case 'c', 'C' -> editor.beginAction(character);
            case 'v', 'V' -> editor.beginVisualSelection(character == 'V');
            case 'i', 'I', 'd', 'D', 'x', 'X', 'p', 'P' ->
                    editor.setStatusMessage("Safe mode: editing is disabled");
            default -> {
            }
        }
    }

    private static PaneState.Direction directionFor(KeyType keyType) {
        return switch (keyType) {
            case ArrowLeft -> PaneState.Direction.LEFT;
            case ArrowRight -> PaneState.Direction.RIGHT;
            case ArrowUp -> PaneState.Direction.UP;
            case ArrowDown -> PaneState.Direction.DOWN;
            default -> null;
        };
    }
}
