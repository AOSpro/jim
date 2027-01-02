package com.aospro.jim.core;

import com.googlecode.lanterna.input.KeyStroke;
import com.googlecode.lanterna.input.KeyType;
import com.aospro.jim.io.ClipboardRegisters;
import com.aospro.jim.io.JimConfig;
import com.aospro.jim.modes.EditorMode;
import com.aospro.jim.states.PaneState;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EditorTest {
    @Test
    void entersInsertModeEditsTextAndReturnsToNormalMode() {
        Editor editor = new Editor();

        press(editor, 'i');
        press(editor, 'a');
        press(editor, 'b');
        press(editor, KeyType.Enter);
        press(editor, 'c');
        press(editor, KeyType.Escape);

        assertEquals(EditorMode.NORMAL, editor.getMode());
        assertEquals("ab", editor.getBuffer().getLine(0));
        assertEquals("c", editor.getBuffer().getLine(1));
        assertEquals(1, editor.getCursorRow());
        assertEquals(0, editor.getCursorColumn());
    }

    @Test
    void normalModeNavigationStaysWithinBufferBounds() {
        Editor editor = new Editor();
        press(editor, 'i');
        press(editor, 'a');
        press(editor, 'b');
        press(editor, KeyType.Enter);
        press(editor, 'c');
        press(editor, KeyType.Escape);
        press(editor, KeyType.ArrowDown);
        press(editor, KeyType.ArrowRight);

        assertEquals(1, editor.getCursorRow());
        assertEquals(0, editor.getCursorColumn());
        press(editor, KeyType.ArrowUp);
        press(editor, KeyType.ArrowLeft);
        assertEquals(0, editor.getCursorRow());
        assertEquals(0, editor.getCursorColumn());
    }

    @Test
    void lowercaseAndUppercaseInsertUseCursorRelativePosition() {
        Editor editor = new Editor();
        editor.getBuffer().setLogicalText("abc");
        editor.setCursor(0, 1);

        press(editor, 'I');
        press(editor, 'X');
        press(editor, KeyType.Escape);
        assertEquals("aXbc", editor.getBuffer().getLogicalText());

        editor.setCursor(0, 1);
        press(editor, 'i');
        press(editor, 'Y');
        press(editor, KeyType.Escape);
        assertEquals("aXYbc", editor.getBuffer().getLogicalText());
    }

    @Test
    void wordAndLineNavigationUseCasingDirections() {
        Editor editor = new Editor();
        editor.getBuffer().setLogicalText("one two\nthree\nfour");
        editor.setCursor(0, 4);

        press(editor, 'w');
        assertEquals(6, editor.getCursorColumn());

        press(editor, 'l');
        assertEquals(1, editor.getCursorRow());
    }

    @Test
    void gotoActionsUseTopAndBottomDirections() {
        Editor editor = new Editor();
        editor.getBuffer().setLogicalText("one\ntwo\nthree");
        editor.setCursor(2, 1);

        press(editor, 'G');
        press(editor, '1');
        press(editor, KeyType.Enter);
        assertEquals(0, editor.getCursorRow());

        press(editor, 'g');
        press(editor, '1');
        press(editor, KeyType.Enter);
        assertEquals(2, editor.getCursorRow());
    }

    @Test
    void visualReplaceReplacesTheCurrentCharacter() {
        Editor editor = new Editor();
        editor.getBuffer().setLogicalText("abc");
        editor.setCursor(0, 1);

        press(editor, 'v');
        press(editor, 'r');
        press(editor, 'X');

        assertEquals("aXc", editor.getBuffer().getLogicalText());
        assertEquals(EditorMode.NORMAL, editor.getMode());
        assertEquals(1, editor.getCursorColumn());
    }

    @Test
    void opensAndSavesUtf8FileWithItsLineEndings(@TempDir Path directory) throws IOException {
        Path file = directory.resolve("notes.txt");
        String originalText = "café\r\nsecond line\r\n";
        Files.writeString(file, originalText, StandardCharsets.UTF_8);

        Editor editor = new Editor();
        editor.openFile(file);

        assertEquals("notes.txt", editor.getFileName());
        assertEquals(originalText, editor.getBuffer().getText());
        assertFalse(editor.isModified());

        press(editor, 'I');
        press(editor, '!');
        press(editor, KeyType.Escape);
        assertTrue(editor.isModified());

        typeCommand(editor, "w");

        assertEquals("!café\r\nsecond line\r\n",
                Files.readString(file, StandardCharsets.UTF_8));
        assertFalse(editor.isModified());
        assertEquals("Wrote notes.txt", editor.getStatusMessage());
    }

    @Test
    void writeAndQuitCanCreateANewFile(@TempDir Path directory) throws IOException {
        Path file = directory.resolve("new file.txt");
        Editor editor = new Editor();
        press(editor, 'i');
        press(editor, 'n');
        press(editor, 'e');
        press(editor, 'w');
        press(editor, KeyType.Escape);

        typeCommand(editor, "wq " + file);

        assertTrue(editor.shouldQuit());
        assertEquals("new", Files.readString(file, StandardCharsets.UTF_8));
        assertFalse(editor.isModified());
    }

    @Test
    void refusesToQuitWithUnsavedChangesButAllowsForcedQuit() {
        Editor editor = new Editor();
        press(editor, 'i');
        press(editor, 'x');
        press(editor, KeyType.Escape);

        typeCommand(editor, "q");

        assertFalse(editor.shouldQuit());
        assertEquals("Unsaved changes (use :w or :q! to quit)", editor.getStatusMessage());

        typeCommand(editor, "q!");
        assertTrue(editor.shouldQuit());
    }

    @Test
    void failedSaveKeepsTheBufferDirty(@TempDir Path directory) throws IOException {
        Path file = directory.resolve("notes.txt");
        Files.writeString(file, "text", StandardCharsets.UTF_8);
        Editor editor = new Editor();
        editor.openFile(file);
        press(editor, 'I');
        press(editor, '!');
        press(editor, KeyType.Escape);

        typeCommand(editor, "w " + directory);

        assertTrue(editor.isModified());
        assertTrue(editor.getStatusMessage().startsWith("Write failed:"));
    }

    @Test
    void helpPageCanBeDismissedWithoutForwardingItsKey() {
        Editor editor = new Editor();
        typeCommand(editor, "help");

        assertTrue(editor.isHelpVisible());
        assertEquals(EditorMode.NORMAL, editor.getMode());
        assertTrue(editor.getHelpLines().contains("JIM - Help"));

        press(editor, 'i');
        assertFalse(editor.isHelpVisible());
        assertEquals(EditorMode.NORMAL, editor.getMode());
        assertEquals("", editor.getBuffer().getLine(0));

        press(editor, 'i');
        assertEquals(EditorMode.INSERT, editor.getMode());
    }

    @Test
    void undoAndRedoRestoreTextAndSavedState() {
        Editor editor = new Editor();
        press(editor, 'i');
        press(editor, 'x');
        press(editor, KeyType.Escape);

        press(editor, 'u');
        assertEquals("", editor.getBuffer().getText());
        assertFalse(editor.isModified());

        editor.handleKey(new KeyStroke('r', true, false));
        assertEquals("", editor.getBuffer().getText());
        press(editor, 'r');
        assertEquals("x", editor.getBuffer().getText());
        assertTrue(editor.isModified());
    }

    @Test
    void wordMotionKeysAndEnterAreUnboundInNormalMode() {
        Editor editor = new Editor();
        press(editor, 'i');
        for (char character : "one two".toCharArray()) {
            press(editor, character);
        }
        press(editor, KeyType.Escape);
        press(editor, KeyType.Enter);
        press(editor, 'w');
        press(editor, 'b');
        press(editor, 'e');
        press(editor, 'h');
        press(editor, 'j');
        press(editor, 'k');
        press(editor, 'l');
        assertEquals("one two", editor.getBuffer().getText());
        assertEquals(0, editor.getCursorRow());
        assertEquals(6, editor.getCursorColumn());
    }

    @Test
    void deletesWholeLinesWithActionAndLineTarget() {
        Editor editor = new Editor();
        editor.getBuffer().setText("first\nsecond");
        press(editor, 'd');
        press(editor, 'l');

        assertEquals("second", editor.getBuffer().getText());

        press(editor, 'u');
        press(editor, KeyType.ArrowDown);
        press(editor, KeyType.ArrowRight);
        assertEquals(1, editor.getCursorRow());
        assertEquals(1, editor.getCursorColumn());
    }

    @Test
    void copiesDeletesAndPastesUsingComposableTargets() {
        ClipboardRegisters clipboard = ClipboardRegisters.inMemory();
        Editor editor = new Editor(null, clipboard, null);
        editor.getBuffer().setText("abc");
        press(editor, KeyType.ArrowRight);

        press(editor, 'c');
        assertEquals('c', editor.getPendingAction());
        press(editor, 'w');
        assertEquals("abc", clipboard.get("0"));

        press(editor, 'd');
        press(editor, 'w');
        assertEquals("", editor.getBuffer().getText());
        press(editor, 'p');
        press(editor, 'l');
        assertEquals("abc", editor.getBuffer().getText());
    }

    @Test
    void pendingActionExpiresWithoutChangingTextOrShowingAnError() {
        Editor editor = new Editor();
        editor.getBuffer().setText("unchanged");
        press(editor, 'd');

        assertEquals('d', editor.getPendingAction());
        editor.expirePendingAction(System.nanoTime() + 250_000_000L);

        assertEquals("unchanged", editor.getBuffer().getText());
        assertEquals(null, editor.getPendingAction());
        assertEquals("", editor.getStatusMessage());
    }

    @Test
    void numericLineTargetExecutesWhenItsTimeoutCompletes() {
        Editor editor = new Editor();
        editor.getBuffer().setText("first\nsecond");
        press(editor, 'd');
        press(editor, '2');

        assertEquals("first\nsecond", editor.getBuffer().getText());
        press(editor, KeyType.Enter);
        assertEquals("first", editor.getBuffer().getText());
    }

    @Test
    void openingFileLoadsMatchingFiletypeSettings(@TempDir Path directory) throws IOException {
        JimConfig config = JimConfig.load(directory);
        Files.writeString(directory.resolve("ft/java.jim"), "indent=4\n");
        Editor editor = new Editor(config, ClipboardRegisters.inMemory(), null);

        editor.openFile(directory.resolve("Example.JAVA"));

        assertTrue(editor.isJavaFile());
        assertEquals("4", editor.getFiletypeSettings().getProperty("indent"));
    }

    @Test
    void searchesAndSubstitutesWithoutChangingCrLfLineEndings() throws IOException {
        Editor editor = new Editor();
        editor.getBuffer().setText("one one\r\nother\r\n");

        typeCommand(editor, "search other");
        assertEquals(1, editor.getCursorRow());

        typeCommand(editor, "%s/one/two/g");

        assertEquals("two two\r\nother\r\n", editor.getBuffer().getText());
        assertTrue(editor.isModified());
    }

    @Test
    void workspaceCommandsManageWorkingDirectoryAndFiles(@TempDir Path directory)
            throws IOException {
        Editor editor = new Editor();
        typeCommand(editor, "cd " + directory);
        assertEquals(directory.toAbsolutePath().normalize(), editor.getWorkingDirectory());
        typeCommand(editor, "pwd");
        assertEquals(directory.toAbsolutePath().normalize().toString(),
                editor.getStatusMessage());

        typeCommand(editor, "mkdir nested");
        assertTrue(Files.isDirectory(directory.resolve("nested")));

        Files.writeString(directory.resolve("note.txt"), "note");
        typeCommand(editor, "ls");
        assertTrue(editor.isOutputVisible());
        assertTrue(editor.getOutputLines().contains("note.txt"));

        press(editor, KeyType.Escape);
        typeCommand(editor, "rm note.txt");
        assertFalse(Files.exists(directory.resolve("note.txt")));
        typeCommand(editor, "rm nested");
        assertTrue(Files.isDirectory(directory.resolve("nested")));
        assertTrue(editor.getStatusMessage().startsWith("Refusing to remove directory:"));
    }

    @Test
    void filesInsideDefaultsDirectoryOpenInSafeMode(@TempDir Path directory) throws IOException {
        Path defaults = Files.createDirectories(directory.resolve("defaults"));
        Path helpFile = defaults.resolve("help.jim");
        Files.writeString(helpFile, "JIM - Help");
        Editor editor = new Editor();

        editor.openFile(helpFile);

        assertTrue(editor.isSafeMode());
        press(editor, 'i');
        assertEquals(EditorMode.SAFE, editor.getMode());
        assertEquals("Safe mode: editing is disabled", editor.getStatusMessage());
        press(editor, KeyType.Delete);
        assertEquals("JIM - Help", editor.getBuffer().getText());

        typeCommand(editor, "w");
        assertEquals("Safe mode: saving is disabled", editor.getStatusMessage());
        assertFalse(editor.isModified());
    }

    @Test
    void registerCommandShowsAllOrOneNumberedRegister() {
        ClipboardRegisters clipboard = ClipboardRegisters.inMemory();
        clipboard.set("0", "latest");
        clipboard.set("7", "seventh");
        Editor editor = new Editor(null, clipboard, null);

        typeCommand(editor, "register");
        assertTrue(editor.isOutputVisible());
        assertEquals("0: latest", editor.getOutputLines().get(0));
        assertEquals("7: seventh", editor.getOutputLines().get(7));

        press(editor, KeyType.Escape);
        typeCommand(editor, "register 7");
        assertTrue(editor.isOutputVisible());
        assertEquals(List.of("7: seventh"), editor.getOutputLines());

        press(editor, KeyType.Escape);
        typeCommand(editor, "register x");
        assertEquals("Usage: :register [0-9]", editor.getStatusMessage());
    }

    @Test
    void splitCommandsOpenAndDuplicatePanesAndCtrlWChangesFocus(@TempDir Path directory)
            throws IOException {
        Path file = directory.resolve("other.txt");
        Files.writeString(file, "other");
        Editor editor = new Editor();
        editor.getBuffer().setText("current");

        typeCommand(editor, "vs " + file);
        assertEquals(2, editor.getPaneCount());
        assertEquals("other.txt", editor.getFileName());
        assertEquals(PaneState.Orientation.VERTICAL, editor.getSplitOrientation());

        editor.handleKey(new KeyStroke('w', true, false));
        assertEquals("No Name", editor.getFileName());
        assertEquals("current", editor.getBuffer().getText());

        typeCommand(editor, "hs");
        assertEquals(3, editor.getPaneCount());
        assertEquals("current", editor.getBuffer().getText());
        assertEquals(PaneState.Orientation.HORIZONTAL, editor.getSplitOrientation());
        press(editor, 'I');
        press(editor, '!');
        press(editor, KeyType.Escape);
        editor.handleKey(new KeyStroke('w', true, false));
        assertEquals("!current", editor.getBuffer().getText());
        typeCommand(editor, "q!");
        assertEquals(2, editor.getPaneCount());
    }

    @Test
    void directionalPaneKeysFocusAndResizeAdjacentPane() {
        Editor editor = new Editor();
        typeCommand(editor, "vs");

        assertEquals(0.5, editor.getPaneSize(0));
        assertEquals(0.5, editor.getPaneSize(1));
        assertFalse(editor.isActivePane());

        editor.handleKey(new KeyStroke(KeyType.ArrowLeft, true, false));
        assertTrue(editor.isActivePane());

        editor.handleKey(new KeyStroke(KeyType.ArrowRight, false, false, true));
        assertEquals(0.55, editor.getPaneSize(0), 0.0001);
        assertEquals(0.45, editor.getPaneSize(1), 0.0001);
        assertEquals(1.0, editor.getPaneSize(0) + editor.getPaneSize(1), 0.0001);

        editor.handleKey(new KeyStroke(KeyType.ArrowLeft, true, false));
        assertEquals(0.55, editor.getPaneSize(0), 0.0001);
        editor.handleKey(new KeyStroke(KeyType.ArrowLeft, false, false, true));
        assertEquals(0.55, editor.getPaneSize(0), 0.0001);
    }

    private static void typeCommand(Editor editor, String command) {
        press(editor, ':');
        for (char character : command.toCharArray()) {
            press(editor, character);
        }
        press(editor, KeyType.Enter);
    }

    private static void press(Editor editor, char character) {
        editor.handleKey(new KeyStroke(character, false, false));
    }

    private static void press(Editor editor, KeyType keyType) {
        editor.handleKey(new KeyStroke(keyType));
    }
}
