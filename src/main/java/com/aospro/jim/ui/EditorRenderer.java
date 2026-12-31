package com.aospro.jim.ui;

import com.aospro.jim.core.Editor;
import com.aospro.jim.core.Editor.PaneView;
import com.aospro.jim.modes.EditorMode;
import com.aospro.jim.states.PaneState;
import com.googlecode.lanterna.TerminalPosition;
import com.googlecode.lanterna.TerminalSize;
import com.googlecode.lanterna.TextColor;
import com.googlecode.lanterna.graphics.TextGraphics;
import com.googlecode.lanterna.screen.Screen;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class EditorRenderer {
    private static final List<String> HELP_LINES = List.of(
            "JIM - Help",
            "",
            "Modes",
            "  NORMAL: arrows move; Ctrl+arrows focus panes; Shift+arrows resize panes",
            "  NORMAL: i to insert; : command; Ctrl+W switches panes",
            "  INSERT: type to edit; Enter inserts a line; Backspace deletes; Esc returns to NORMAL",
            "  COMMAND: type a command and press Enter; Up/Down history; Esc cancels",
            "  NORMAL: w/W, l/L, f/F<char>, g<num>, gg/G; / search, n/N repeat",
            "  NORMAL: d/D, c/C, x/X, p/P + optional 0-9/+ register + target",
            "  INSERT: Ctrl+Space autocomplete; arrows, Enter confirm, Esc dismiss",
            "",
            "Commands",
            "  :pwd       Show working directory",
            "  :cd [path] Change working directory (defaults to home)",
            "  :mkdir dir Create directories",
            "  :ls [path] List directory contents",
            "  :rm file   Remove a file (directories are refused)",
            "  :vs [path] Split vertically; optional path opens in the new pane",
            "  :hs [path] Split horizontally; optional path opens in the new pane",
            "  :w [path]  Save the current file, or save to path",
            "  :wq [path] Save and quit",
            "  :q         Quit when there are no unsaved changes",
            "  :q!        Quit without saving",
            "  :s/old/new/[g]  Replace on the current line",
            "  :%s/old/new/[g] Replace throughout the buffer",
            "  :help      Show this help page",
            "",
            "Press any key to return to the editor"
    );

    private final Map<Editor, Viewport> viewports = new HashMap<>();

    public void draw(Screen screen, Editor editor) throws IOException {
        screen.doResizeIfNecessary();
        TerminalSize size = screen.getTerminalSize();
        int width = size.getColumns();
        int height = size.getRows();
        screen.clear();
        TextGraphics graphics = screen.newTextGraphics();

        List<PaneView> panes = editor.getPanes().stream().map(Editor::toPaneView).toList();
        boolean activeCursorDrawn = false;
        double cumulativeSize = 0;
        for (int index = 0; index < panes.size(); index++) {
            int x;
            int y;
            int paneWidth;
            int paneHeight;
            if (panes.size() == 1) {
                x = 0;
                y = 0;
                paneWidth = width;
                paneHeight = height;
            } else if (editor.getSplitOrientation() == PaneState.Orientation.HORIZONTAL) {
                x = 0;
                y = (int) Math.round(height * cumulativeSize);
                cumulativeSize += editor.getPaneSize(index);
                paneWidth = width;
                int end = index == panes.size() - 1
                        ? height
                        : (int) Math.round(height * cumulativeSize);
                paneHeight = end - y;
            } else {
                x = (int) Math.round(width * cumulativeSize);
                cumulativeSize += editor.getPaneSize(index);
                y = 0;
                int end = index == panes.size() - 1
                        ? width
                        : (int) Math.round(width * cumulativeSize);
                paneWidth = end - x;
                paneHeight = height;
            }
            PaneView pane = panes.get(index);
            boolean active = pane.pane() == editor.activePane();
            Viewport viewport = viewports.computeIfAbsent(pane.pane(), ignored -> new Viewport());
            drawPane(graphics, pane, viewport, x, y, paneWidth, paneHeight, active, index + 1,
                    panes.size());
            if (active && paneWidth > 0 && paneHeight > 0) {
                positionCursor(screen, pane, viewport, x, y, paneWidth, paneHeight);
                activeCursorDrawn = true;
            }
        }
        if (!activeCursorDrawn && width > 0 && height > 0) {
            screen.setCursorPosition(new TerminalPosition(0, 0));
        }
        screen.refresh();
    }

    private void drawPane(
            TextGraphics graphics,
            PaneView editor,
            Viewport viewport,
            int x,
            int y,
            int width,
            int height,
            boolean active,
            int paneIndex,
            int paneCount) {
        if (width <= 0 || height <= 0) {
            return;
        }
        int bodyHeight = Math.max(0, height - 1);
        int lineNumberWidth = lineNumberWidth(editor.buffer().getLineCount());
        int gutterWidth = Math.min(width, lineNumberWidth);
        keepCursorVisible(editor, viewport, bodyHeight,
                Math.max(1, width - gutterWidth));

        if (editor.helpVisible()) {
            drawHelp(graphics, x, y, width, bodyHeight);
        } else if (editor.outputVisible()) {
            drawOutput(graphics, editor.outputLines(), x, y, width, bodyHeight);
        } else {
            drawBuffer(graphics, editor, viewport, x, y, width, bodyHeight,
                    lineNumberWidth, gutterWidth);
        }
        drawStatusBar(graphics, editor, x, y + height - 1, width,
                active, paneIndex, paneCount);
    }

    private void drawBuffer(
            TextGraphics graphics,
            PaneView editor,
            Viewport viewport,
            int x,
            int y,
            int width,
            int bodyHeight,
            int lineNumberWidth,
            int gutterWidth) {
        boolean inBlockComment = false;
        if (editor.isJavaFile()) {
            for (int row = 0; row < viewport.firstVisibleRow; row++) {
                inBlockComment = SyntaxHighlighter.endsInBlockComment(
                        editor.buffer().getLine(row), inBlockComment);
            }
        }
        for (int screenRow = 0; screenRow < bodyHeight; screenRow++) {
            int bufferRow = viewport.firstVisibleRow + screenRow;
            graphics.setForegroundColor(TextColor.ANSI.WHITE);
            if (bufferRow >= editor.buffer().getLineCount()) {
                graphics.putString(x, y + screenRow, "~");
                continue;
            }

            String lineNumber = String.format("%" + (lineNumberWidth - 1) + "d ",
                    bufferRow + 1);
            graphics.putString(x, y + screenRow, fit(lineNumber, gutterWidth));

            String line = editor.buffer().getLine(bufferRow);
            int start = Math.min(viewport.firstVisibleColumn, line.length());
            int end = Math.min(line.length(), start + Math.max(0, width - gutterWidth));
            if (start < end) {
                String visibleLine = line.substring(start, end);
                if (editor.isJavaFile()) {
                    boolean visibleBlockComment = SyntaxHighlighter.endsInBlockComment(
                            line.substring(0, start), inBlockComment);
                    SyntaxHighlighter.drawJavaLine(graphics, x + gutterWidth, y + screenRow,
                            visibleLine, visibleBlockComment);
                } else if (!editor.filetypeSettings().isEmpty()) {
                    SyntaxHighlighter.drawConfiguredLine(graphics, x + gutterWidth, y + screenRow,
                            visibleLine, inBlockComment, editor.filetypeSettings());
                } else {
                    graphics.putString(x + gutterWidth, y + screenRow, visibleLine);
                }
            }
            if (editor.isJavaFile()) {
                inBlockComment = SyntaxHighlighter.endsInBlockComment(line, inBlockComment);
            }
        }
    }

    private void drawStatusBar(
            TextGraphics graphics,
            PaneView editor,
            int x,
            int y,
            int width,
            boolean active,
            int paneIndex,
            int paneCount) {
        if (width == 0) {
            return;
        }
        graphics.setBackgroundColor(active ? TextColor.ANSI.BLUE : TextColor.ANSI.BLACK);
        graphics.setForegroundColor(TextColor.ANSI.WHITE);
        graphics.fillRectangle(new TerminalPosition(x, y), new TerminalSize(width, 1), ' ');

        String status = editor.mode().name() + " | " + editor.fileName()
                + (editor.isModified() ? " [+]" : "") + " | "
                + (editor.cursorRow() + 1) + ":" + (editor.cursorColumn() + 1);
        if (paneCount > 1) {
            status += " | PANE " + paneIndex + (active ? "*" : "");
        }
        if (editor.pendingAction() != null) {
            status += " | PENDING: " + editor.pendingAction();
        }
        if (!editor.statusMessage().isEmpty()) {
            status += " | " + editor.statusMessage();
        }
        if (editor.helpVisible()) {
            status = "HELP | Press any key to return";
        } else if (editor.mode() == EditorMode.COMMAND && active) {
            status = editor.commandLine();
        }
        graphics.putString(x, y, fit(status, width));
    }

    private static void drawHelp(TextGraphics graphics, int x, int y, int width, int bodyHeight) {
        for (int row = 0; row < Math.min(bodyHeight, HELP_LINES.size()); row++) {
            graphics.putString(x, y + row, fit(HELP_LINES.get(row), width));
        }
    }

    private static void drawOutput(
            TextGraphics graphics,
            List<String> lines,
            int x,
            int y,
            int width,
            int bodyHeight) {
        for (int row = 0; row < Math.min(bodyHeight, lines.size()); row++) {
            graphics.putString(x, y + row, fit(lines.get(row), width));
        }
    }

    private static void positionCursor(
            Screen screen,
            PaneView editor,
            Viewport viewport,
            int x,
            int y,
            int width,
            int height) {
        if (width == 0 || height == 0) {
            return;
        }
        int bodyHeight = Math.max(0, height - 1);
        int gutterWidth = Math.min(width, lineNumberWidth(editor.buffer().getLineCount()));
        int column;
        int row;
        if (editor.helpVisible() || editor.outputVisible()) {
            column = x;
            row = y + height - 1;
        } else if (editor.mode() == EditorMode.COMMAND) {
            column = x + Math.min(editor.commandCursor(), width - 1);
            row = y + height - 1;
        } else {
            column = x + gutterWidth + editor.cursorColumn() - viewport.firstVisibleColumn;
            row = y + editor.cursorRow() - viewport.firstVisibleRow;
            if (bodyHeight == 0) {
                row = y + height - 1;
            }
            column = Math.max(x, Math.min(column, x + width - 1));
            row = Math.max(y, Math.min(row, y + height - 1));
        }
        screen.setCursorPosition(new TerminalPosition(column, row));
    }

    private static void keepCursorVisible(
            PaneView editor,
            Viewport viewport,
            int bodyHeight,
            int textWidth) {
        if (bodyHeight > 0) {
            if (editor.cursorRow() < viewport.firstVisibleRow) {
                viewport.firstVisibleRow = editor.cursorRow();
            } else if (editor.cursorRow() >= viewport.firstVisibleRow + bodyHeight) {
                viewport.firstVisibleRow = editor.cursorRow() - bodyHeight + 1;
            }
        }
        int cursorColumn = editor.cursorColumn();
        if (cursorColumn < viewport.firstVisibleColumn) {
            viewport.firstVisibleColumn = cursorColumn;
        } else if (cursorColumn >= viewport.firstVisibleColumn + textWidth) {
            viewport.firstVisibleColumn = cursorColumn - textWidth + 1;
        }
    }

    private static int lineNumberWidth(int lineCount) {
        return Math.max(4, Integer.toString(lineCount).length() + 1);
    }

    private static String fit(String text, int width) {
        return text.length() <= width ? text : text.substring(0, width);
    }

    private static final class Viewport {
        private int firstVisibleRow;
        private int firstVisibleColumn;
    }
}
