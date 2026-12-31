package com.aospro.jim.states;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Optional;

public final class UndoRedoState {
    private final Deque<Snapshot> undoHistory = new ArrayDeque<>();
    private final Deque<Snapshot> redoHistory = new ArrayDeque<>();
    private final int maxUndoSteps;

    public UndoRedoState(int maxUndoSteps) {
        this.maxUndoSteps = maxUndoSteps;
    }

    public void clear() {
        undoHistory.clear();
        redoHistory.clear();
    }

    public void record(Snapshot snapshot) {
        undoHistory.addLast(snapshot);
        while (undoHistory.size() > maxUndoSteps) {
            undoHistory.removeFirst();
        }
        redoHistory.clear();
    }

    public boolean canUndo() {
        return !undoHistory.isEmpty();
    }

    public boolean canRedo() {
        return !redoHistory.isEmpty();
    }

    public Optional<Snapshot> undo(Snapshot current) {
        if (undoHistory.isEmpty()) {
            return Optional.empty();
        }
        redoHistory.addLast(current);
        return Optional.of(undoHistory.removeLast());
    }

    public Optional<Snapshot> redo(Snapshot current) {
        if (redoHistory.isEmpty()) {
            return Optional.empty();
        }
        undoHistory.addLast(current);
        return Optional.of(redoHistory.removeLast());
    }

    public void discardLastUndo() {
        if (!undoHistory.isEmpty()) {
            undoHistory.removeLast();
        }
    }
}
