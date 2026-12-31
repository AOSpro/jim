package com.aospro.jim.states;

public final class CursorState {
    private int row;
    private int column;

    public CursorState(int row, int column) {
        this.row = row;
        this.column = column;
    }

    public int row() {
        return row;
    }

    public int column() {
        return column;
    }

    public void set(int row, int column) {
        this.row = row;
        this.column = column;
    }

    public void setRow(int row) {
        this.row = row;
    }

    public void setColumn(int column) {
        this.column = column;
    }

    public void moveRow(int offset) {
        row += offset;
    }

    public void moveColumn(int offset) {
        column += offset;
    }
}
