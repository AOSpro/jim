package com.aospro.jim.modes.visual;

import com.aospro.jim.core.Editor;
import com.aospro.jim.modes.ModeHandler;
import com.googlecode.lanterna.input.KeyStroke;
import com.googlecode.lanterna.input.KeyType;

public final class VisualModeHandler implements ModeHandler {
    private Character pendingTarget;
    private boolean replacePending;

    @Override
    public void setup(Editor editor) {
        pendingTarget = null;
        replacePending = false;
    }

    @Override
    public void handle(Editor editor, KeyStroke key) {
        if (key.getKeyType() == KeyType.Escape) {
            editor.cancelVisualSelection();
            return;
        }
        switch (key.getKeyType()) {
            case ArrowLeft -> {
                editor.moveHorizontal(-1, true);
                return;
            }
            case ArrowRight -> {
                editor.moveHorizontal(1, true);
                return;
            }
            case ArrowUp -> {
                editor.moveVertical(-1);
                return;
            }
            case ArrowDown -> {
                editor.moveVertical(1);
                return;
            }
            default -> {
            }
        }
        Character character = key.getCharacter();
        if (key.getKeyType() != KeyType.Character || character == null) {
            return;
        }
        if (replacePending) {
            editor.replaceCurrentCharacter(character);
            replacePending = false;
            return;
        }
        switch (character) {
            case 'r' -> replacePending = true;
            case 'd' -> editor.deleteVisualSelection();
            case 'c' -> editor.copyVisualSelection();
            default -> {
                if (editor.isVisualTargetPending()) {
                    editor.acceptVisualTarget(character);
                }
            }
        }
    }
}
