package com.aospro.jim.actions;

import com.aospro.jim.states.Snapshot;
import com.aospro.jim.states.UndoRedoState;

import java.util.Optional;

public final class UndoRedoActions {
    private UndoRedoActions() {
    }

    public static Optional<Snapshot> undo(
            UndoRedoState state,
            String text,
            int cursorRow,
            int cursorColumn) {
        return state.undo(new Snapshot(text, cursorRow, cursorColumn));
    }

    public static Optional<Snapshot> redo(
            UndoRedoState state,
            String text,
            int cursorRow,
            int cursorColumn) {
        return state.redo(new Snapshot(text, cursorRow, cursorColumn));
    }
}
