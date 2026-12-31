package com.aospro.jim.states;

import com.aospro.jim.core.Editor;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public final class PaneState {
    public enum Orientation {
        VERTICAL,
        HORIZONTAL
    }

    public enum Direction {
        LEFT,
        RIGHT,
        UP,
        DOWN
    }

    private static final double RESIZE_STEP = 0.05;
    private static final double MIN_PANE_SIZE = 0.1;

    private final List<Editor> panes = new ArrayList<>();
    private final List<Double> paneSizes = new ArrayList<>();
    private int activeIndex;
    private Orientation orientation;
    private Path workingDirectory = Path.of("").toAbsolutePath().normalize();

    public void add(Editor editor) {
        if (panes.isEmpty()) {
            panes.add(editor);
            paneSizes.add(1.0);
            activeIndex = 0;
            return;
        }
        double oldSize = paneSizes.get(activeIndex);
        paneSizes.set(activeIndex, oldSize / 2);
        panes.add(editor);
        paneSizes.add(oldSize / 2);
        activeIndex = panes.size() - 1;
    }

    public void remove(Editor editor) {
        int index = panes.indexOf(editor);
        if (index < 0) {
            return;
        }
        panes.remove(index);
        double removedSize = paneSizes.remove(index);
        if (panes.isEmpty()) {
            activeIndex = 0;
        } else {
            int neighbor = index > 0 ? index - 1 : 0;
            paneSizes.set(neighbor, paneSizes.get(neighbor) + removedSize);
            if (index < activeIndex) {
                activeIndex--;
            } else if (activeIndex >= panes.size()) {
                activeIndex = panes.size() - 1;
            }
        }
    }

    public double paneSize(int index) {
        return paneSizes.get(index);
    }

    public boolean focus(Direction direction) {
        int nextIndex = adjacentIndex(direction);
        if (nextIndex < 0) {
            return false;
        }
        activeIndex = nextIndex;
        return true;
    }

    public boolean resizeActive(Direction direction) {
        int neighbor = neighborIndex(direction);
        if (neighbor < 0) {
            return false;
        }
        double neighborSize = paneSizes.get(neighbor);
        if (neighborSize <= MIN_PANE_SIZE) {
            return false;
        }
        double amount = Math.min(RESIZE_STEP, neighborSize - MIN_PANE_SIZE);
        paneSizes.set(neighbor, neighborSize - amount);
        paneSizes.set(activeIndex, paneSizes.get(activeIndex) + amount);
        return true;
    }

    private int adjacentIndex(Direction direction) {
        return switch (direction) {
            case LEFT -> orientation == Orientation.VERTICAL && activeIndex > 0
                    ? activeIndex - 1 : -1;
            case RIGHT -> orientation == Orientation.VERTICAL && activeIndex + 1 < panes.size()
                    ? activeIndex + 1 : -1;
            case UP -> orientation == Orientation.HORIZONTAL && activeIndex > 0
                    ? activeIndex - 1 : -1;
            case DOWN -> orientation == Orientation.HORIZONTAL && activeIndex + 1 < panes.size()
                    ? activeIndex + 1 : -1;
        };
    }

    private int neighborIndex(Direction direction) {
        return switch (direction) {
            case LEFT -> orientation == Orientation.VERTICAL && activeIndex > 0
                    ? activeIndex - 1 : -1;
            case RIGHT -> orientation == Orientation.VERTICAL && activeIndex + 1 < panes.size()
                    ? activeIndex + 1 : -1;
            case UP -> orientation == Orientation.HORIZONTAL && activeIndex > 0
                    ? activeIndex - 1 : -1;
            case DOWN -> orientation == Orientation.HORIZONTAL && activeIndex + 1 < panes.size()
                    ? activeIndex + 1 : -1;
        };
    }

    public Editor activePane() {
        return panes.get(activeIndex);
    }

    public List<Editor> panes() {
        return List.copyOf(panes);
    }

    public int paneCount() {
        return panes.size();
    }

    public void focusNext() {
        activeIndex = (activeIndex + 1) % panes.size();
    }

    public void setOrientation(Orientation orientation) {
        if (this.orientation == orientation) {
            return;
        }
        this.orientation = orientation;
        if (!paneSizes.isEmpty()) {
            double equalSize = 1.0 / paneSizes.size();
            for (int index = 0; index < paneSizes.size(); index++) {
                paneSizes.set(index, equalSize);
            }
        }
    }

    public Orientation orientation() {
        return orientation;
    }

    public Path workingDirectory() {
        return workingDirectory;
    }

    public void setWorkingDirectory(Path workingDirectory) {
        this.workingDirectory = workingDirectory;
    }
}
