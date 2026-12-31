package com.aospro.jim.ui;

import com.aospro.jim.core.Editor;
import com.aospro.jim.core.EditorMode;
import com.googlecode.lanterna.TerminalPosition;
import com.googlecode.lanterna.TerminalSize;
import com.googlecode.lanterna.TextColor;
import com.googlecode.lanterna.graphics.TextGraphics;
import com.googlecode.lanterna.screen.Screen;

import java.io.IOException;
import java.util.List;

public final class EditorRenderer {
    private static final List<String> HELP_LINES = List.of(
            "JIM - Help",
            "",
            "Modes",
            "  NORMAL: arrows move; i to insert; : command",
            "  INSERT: type to edit; Enter inserts a line; Backspace deletes; Esc returns to NORMAL",
            "  COMMAND: type a command and press Enter; Up/Down history; Esc cancels",
            "  NORMAL: w/W, l/L, f/F<char>, g<num>, gg/G; / search, n/N repeat",
            "  NORMAL: d/D, c/C, x/X, p/P + optional 0-9/+ register + target",
            "  INSERT: Ctrl+Space autocomplete; arrows, Enter confirm, Esc dismiss",
            "",
            "Commands",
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

    private int firstVisibleRow;
    private int firstVisibleColumn;

    public void draw(Screen screen, Editor editor) throws IOException {
        screen.doResizeIfNecessary();
        TerminalSize size = screen.getTerminalSize();
        int width = size.getColumns();
        int height = size.getRows();
        int bodyHeight = Math.max(0, height - 1);
        int lineNumberWidth = lineNumberWidth(editor.getBuffer().getLineCount());
        int gutterWidth = Math.min(width, lineNumberWidth);

        keepCursorVisible(editor, bodyHeight, Math.max(1, width - gutterWidth));
        screen.clear();
        TextGraphics graphics = screen.newTextGraphics();

        if (editor.isHelpVisible()) {
            drawHelp(graphics, width, bodyHeight);
        } else {
            boolean inBlockComment = false;
            if (editor.isJavaFile()) {
                for (int row = 0; row < firstVisibleRow; row++) {
                    inBlockComment = SyntaxHighlighter.endsInBlockComment(
                            editor.getBuffer().getLine(row), inBlockComment);
                }
            }
            for (int screenRow = 0; screenRow < bodyHeight; screenRow++) {
                int bufferRow = firstVisibleRow + screenRow;
                graphics.setForegroundColor(TextColor.ANSI.WHITE);
                if (bufferRow >= editor.getBuffer().getLineCount()) {
                    graphics.putString(0, screenRow, "~");
                    continue;
                }

                String lineNumber = String.format("%" + (lineNumberWidth - 1) + "d ",
                        bufferRow + 1);
                graphics.putString(0, screenRow, fit(lineNumber, gutterWidth));

                String line = editor.getBuffer().getLine(bufferRow);
                int start = Math.min(firstVisibleColumn, line.length());
                int end = Math.min(line.length(), start + Math.max(0, width - gutterWidth));
                if (start < end) {
                    String visibleLine = line.substring(start, end);
                    if (editor.isJavaFile()) {
                        boolean visibleBlockComment = SyntaxHighlighter.endsInBlockComment(
                                line.substring(0, start), inBlockComment);
                        SyntaxHighlighter.drawJavaLine(graphics, gutterWidth, screenRow,
                                visibleLine, visibleBlockComment);
                    } else if (!editor.getFiletypeSettings().isEmpty()) {
                        SyntaxHighlighter.drawConfiguredLine(graphics, gutterWidth, screenRow,
                                visibleLine, inBlockComment, editor.getFiletypeSettings());
                    } else {
                        graphics.putString(gutterWidth, screenRow, visibleLine);
                    }
                }
                if (editor.isJavaFile()) {
                    inBlockComment = SyntaxHighlighter.endsInBlockComment(line, inBlockComment);
                }
            }
        }

        drawStatusBar(graphics, editor, width, height - 1);
        positionCursor(screen, editor, width, height, bodyHeight, gutterWidth);
        screen.refresh();
    }

    private void drawStatusBar(TextGraphics graphics, Editor editor, int width, int row) {
        if (row < 0 || width == 0) {
            return;
        }
        graphics.setBackgroundColor(TextColor.ANSI.BLUE);
        graphics.setForegroundColor(TextColor.ANSI.WHITE);
        graphics.fillRectangle(new TerminalPosition(0, row), new TerminalSize(width, 1), ' ');

        String status = editor.getMode().name() + " | " + editor.getFileName()
                + (editor.isModified() ? " [+]" : "") + " | "
                + (editor.getCursorRow() + 1) + ":" + (editor.getCursorColumn() + 1);
        if (editor.getPendingAction() != null) {
            status += " | PENDING: " + editor.getPendingAction();
        }
        if (!editor.getStatusMessage().isEmpty()) {
            status += " | " + editor.getStatusMessage();
        }
        if (editor.isHelpVisible()) {
            status = "HELP | Press any key to return";
        } else if (editor.getMode() == EditorMode.COMMAND) {
            status = editor.getCommandLine();
        }
        graphics.putString(0, row, fit(status, width));
    }

    private static void drawHelp(TextGraphics graphics, int width, int bodyHeight) {
        for (int row = 0; row < Math.min(bodyHeight, HELP_LINES.size()); row++) {
            graphics.putString(0, row, fit(HELP_LINES.get(row), width));
        }
    }

    private void positionCursor(Screen screen, Editor editor, int width, int height,
                                int bodyHeight, int lineNumberWidth) {
        if (width == 0 || height == 0) {
            return;
        }

        int column;
        int row;
        if (editor.isHelpVisible()) {
            column = 0;
            row = height - 1;
        } else if (editor.getMode() == EditorMode.COMMAND) {
            column = Math.min(editor.getCommandLine().length(), width - 1);
            row = height - 1;
        } else {
            column = lineNumberWidth + editor.getCursorColumn() - firstVisibleColumn;
            row = editor.getCursorRow() - firstVisibleRow;
            if (bodyHeight == 0) {
                row = height - 1;
            }
            column = Math.max(0, Math.min(column, width - 1));
            row = Math.max(0, Math.min(row, height - 1));
        }
        screen.setCursorPosition(new TerminalPosition(column, row));
    }

    private void keepCursorVisible(Editor editor, int bodyHeight, int textWidth) {
        if (bodyHeight > 0) {
            if (editor.getCursorRow() < firstVisibleRow) {
                firstVisibleRow = editor.getCursorRow();
            } else if (editor.getCursorRow() >= firstVisibleRow + bodyHeight) {
                firstVisibleRow = editor.getCursorRow() - bodyHeight + 1;
            }
        }

        int cursorColumn = editor.getCursorColumn();
        if (cursorColumn < firstVisibleColumn) {
            firstVisibleColumn = cursorColumn;
        } else if (cursorColumn >= firstVisibleColumn + textWidth) {
            firstVisibleColumn = cursorColumn - textWidth + 1;
        }
    }

    private static int lineNumberWidth(int lineCount) {
        return Math.max(4, Integer.toString(lineCount).length() + 1);
    }

    private static String fit(String text, int width) {
        return text.length() <= width ? text : text.substring(0, width);
    }
}
