package com.aospro.jim;

import com.aospro.jim.core.Editor;
import com.aospro.jim.io.ClipboardRegisters;
import com.aospro.jim.io.CommandHistory;
import com.aospro.jim.io.JimConfig;
import com.aospro.jim.io.SystemClipboard;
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

        Path legacyConfig = Path.of(System.getProperty("user.home"), ".jimrc");
        Path dataDirectory = Path.of(System.getProperty("user.home"), ".jim");
        JimConfig config = JimConfig.load(dataDirectory);
        ClipboardRegisters clipboard = new ClipboardRegisters(
                dataDirectory.resolve("clipboard.jim"), new SystemClipboard());
        CommandHistory history = new CommandHistory(
                dataDirectory.resolve("history.jim"), config.getHistoryMaxSize());
        Editor editor = new Editor(config, clipboard, history);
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
        // TODO: Migration tooling for ~/.jimrc is deferred; v0.2.0 only warns and ignores it.
        if (java.nio.file.Files.exists(legacyConfig)) {
            editor.setStatusMessage("Warning: ~/.jimrc is ignored in v0.2.0; use ~/.jim/config.jim");
        }

        EditorRenderer renderer = new EditorRenderer();

        try (TerminalScreen screen = new DefaultTerminalFactory().createScreen()) {
            screen.startScreen();
            while (!editor.shouldQuit()) {
                renderer.draw(screen, editor);
                KeyStroke key = screen.pollInput();
                if (key != null) {
                    editor.handleKey(key);
                }
                editor.expirePendingAction(System.nanoTime());
                if (key == null) {
                    try {
                        Thread.sleep(10);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        throw new IOException("Editor event loop interrupted", e);
                    }
                }
            }
        }
    }
}
