package com.aospro.jim;

import com.aospro.jim.core.Editor;
import com.aospro.jim.core.KeyBindings;
import com.aospro.jim.ui.EditorRenderer;
import com.googlecode.lanterna.input.KeyStroke;
import com.googlecode.lanterna.screen.TerminalScreen;
import com.googlecode.lanterna.terminal.DefaultTerminalFactory;

import java.io.IOException;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;

public final class Main {
    private Main() {
    }

    public static void main(String[] args) throws IOException {
        if (args.length > 1) {
            System.err.println("Usage: jim [file]");
            System.exit(2);
            return;
        }

        Path configPath = Path.of(System.getProperty("user.home"), ".jimrc");
        Editor editor = new Editor(KeyBindings.load(configPath));
        if (args.length == 1) {
            try {
                editor.openFile(Path.of(args[0]));
            } catch (InvalidPathException e) {
                System.err.println("jim: invalid file path: " + e.getInput());
                System.exit(2);
                return;
            } catch (IOException e) {
                System.err.println("jim: cannot open " + args[0] + ": " + e.getMessage());
                System.exit(1);
                return;
            }
        }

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
