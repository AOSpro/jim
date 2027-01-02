package com.aospro.jim.modes.normal;

import com.aospro.jim.core.Editor;
import com.aospro.jim.modes.ModeHandler;
import com.aospro.jim.states.PaneState;
import com.googlecode.lanterna.input.KeyStroke;
import com.googlecode.lanterna.input.KeyType;

public final class NormalModeHandler implements ModeHandler {
    private Boolean pendingFindForward;
    private boolean pendingGoto;
    private boolean gotoFromBottom;
    private final StringBuilder gotoDigits = new StringBuilder();

    @Override
    public void setup(Editor editor) {
        pendingFindForward = null;
        pendingGoto = false;
        gotoFromBottom = false;
        gotoDigits.setLength(0);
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
        if (pendingFindForward != null) {
            if (key.getKeyType() == KeyType.Character && character != null) {
                editor.jumpToCharacter(character, pendingFindForward);
            }
            pendingFindForward = null;
            return;
        }
        if (editor.isActionPending()) {
            if (key.getKeyType() == KeyType.Character && character != null
                    && !key.isCtrlDown() && !key.isAltDown()) {
                editor.acceptAction(character);
            } else if (key.getKeyType() == KeyType.Enter) {
                editor.finishAction();
            } else {
                editor.discardAction();
            }
            return;
        }
        if (pendingGoto) {
            if (key.getKeyType() == KeyType.Character && character != null
                    && character >= '0' && character <= '9') {
                gotoDigits.append(character);
            } else if (key.getKeyType() == KeyType.Enter
                    || (key.getKeyType() == KeyType.Character && character != null)) {
                editor.finishGoto(gotoDigits.toString(), gotoFromBottom);
                pendingGoto = false;
                gotoDigits.setLength(0);
            } else if (key.getKeyType() == KeyType.Escape) {
                pendingGoto = false;
                gotoDigits.setLength(0);
            }
            return;
        }

        if (key.getKeyType() == KeyType.Character && character != null) {
            if (key.isCtrlDown() && character == 'w') {
                editor.focusNextPane();
                return;
            }
            if (key.isCtrlDown() || key.isAltDown()) {
                return;
            }
            switch (character) {
                case 'I' -> editor.enterMode(com.aospro.jim.modes.EditorMode.INSERT);
                case 'i' -> {
                    editor.moveHorizontal(1, true);
                    editor.enterMode(com.aospro.jim.modes.EditorMode.INSERT);
                }
                case '/', ':' -> editor.startCommand(character);
                case 'u' -> editor.undo();
                case 'U' -> editor.undoAll();
                case 'r' -> editor.redo();
                case 'R' -> editor.redoAll();
                case 'n' -> editor.repeatSearch(true);
                case 'N' -> editor.repeatSearch(false);
                case 'w' -> editor.moveWord(1);
                case 'W' -> editor.moveWord(-1);
                case 'l' -> editor.moveVertical(1);
                case 'L' -> editor.moveVertical(-1);
                case 'f' -> pendingFindForward = true;
                case 'F' -> pendingFindForward = false;
                case 'g' -> {
                    pendingGoto = true;
                    gotoFromBottom = true;
                    gotoDigits.setLength(0);
                }
                case 'G' -> {
                    pendingGoto = true;
                    gotoFromBottom = false;
                    gotoDigits.setLength(0);
                }
                case 'v' -> editor.beginVisualSelection(false);
                case 'V' -> editor.beginVisualSelection(true);
                case 'd', 'D', 'c', 'C', 'x', 'X', 'p', 'P' -> editor.beginAction(character);
                default -> {
                }
            }
            return;
        }

        switch (key.getKeyType()) {
            case ArrowLeft -> editor.moveHorizontal(-1, false);
            case ArrowRight -> editor.moveHorizontal(1, false);
            case ArrowUp -> editor.moveVertical(-1);
            case ArrowDown -> editor.moveVertical(1);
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
