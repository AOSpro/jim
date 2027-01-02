package com.aospro.jim.targets;

public record TextRange(int startOffset, int endOffset) {
    public TextRange {
        if (startOffset < 0 || endOffset < startOffset) {
            throw new IllegalArgumentException("Invalid text range");
        }
    }

    public boolean isEmpty() {
        return startOffset == endOffset;
    }
}
