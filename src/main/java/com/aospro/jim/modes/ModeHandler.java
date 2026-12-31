package com.aospro.jim.modes;

import com.aospro.jim.core.Editor;
import com.googlecode.lanterna.input.KeyStroke;

public interface ModeHandler {
    default void setup(Editor editor) {
    }

    void handle(Editor editor, KeyStroke key);
}
