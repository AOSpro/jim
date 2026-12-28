package com.aospro.jim;

import com.aospro.jim.core.Editor;
import com.aospro.jim.ui.EditorRenderer;
import com.googlecode.lanterna.input.KeyStroke;
import com.googlecode.lanterna.screen.TerminalScreen;
import com.googlecode.lanterna.terminal.DefaultTerminalFactory;

import java.io.IOException;

public final class Main {
    private Main() {
    }

    public static void main(String[] args) throws IOException {
        Editor editor = new Editor();
        EditorRenderer renderer = new EditorRenderer();

        try (TerminalScreen screen = new DefaultTerminalFactory().createScreen()) {
            screen.startScreen();
            while (!editor.shouldQuit()) {
                renderer.draw(screen, editor);
                KeyStroke key = screen.readInput();
                if (key == null) {
                    break;
                }
                editor.handleKey(key);
            }
        }
    }
}
