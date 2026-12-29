package com.aospro.jim.buffer;

final class GapBuffer {
    private static final int INITIAL_CAPACITY = 64;

    private char[] data = new char[INITIAL_CAPACITY];
    private int gapStart;
    private int gapEnd = data.length;

    int length() {
        return data.length - (gapEnd - gapStart);
    }

    char charAt(int index) {
        if (index < 0 || index >= length()) {
            throw new IndexOutOfBoundsException("Index is outside the text buffer");
        }
        return data[index < gapStart ? index : index + gapEnd - gapStart];
    }

    String substring(int start, int end) {
        if (start < 0 || end < start || end > length()) {
            throw new IndexOutOfBoundsException("Range is outside the text buffer");
        }
        StringBuilder result = new StringBuilder(end - start);
        for (int index = start; index < end; index++) {
            result.append(charAt(index));
        }
        return result.toString();
    }

    void setText(String text) {
        int capacity = Math.max(INITIAL_CAPACITY, text.length() + INITIAL_CAPACITY);
        data = new char[capacity];
        text.getChars(0, text.length(), data, 0);
        gapStart = text.length();
        gapEnd = capacity;
    }

    void insert(int index, char character) {
        moveGap(index);
        ensureGapCapacity();
        data[gapStart++] = character;
    }

    void delete(int start, int end) {
        if (start < 0 || end < start || end > length()) {
            throw new IndexOutOfBoundsException("Range is outside the text buffer");
        }
        moveGap(start);
        gapEnd += end - start;
    }

    private void moveGap(int index) {
        if (index < 0 || index > length()) {
            throw new IndexOutOfBoundsException("Index is outside the text buffer");
        }
        while (gapStart > index) {
            data[--gapEnd] = data[--gapStart];
        }
        while (gapStart < index) {
            data[gapStart++] = data[gapEnd++];
        }
    }

    private void ensureGapCapacity() {
        if (gapStart < gapEnd) {
            return;
        }
        int oldCapacity = data.length;
        int newCapacity = Math.max(oldCapacity * 2, oldCapacity + INITIAL_CAPACITY);
        char[] expanded = new char[newCapacity];
        int rightLength = oldCapacity - gapEnd;
        int newGapEnd = newCapacity - rightLength;
        System.arraycopy(data, 0, expanded, 0, gapStart);
        System.arraycopy(data, gapEnd, expanded, newGapEnd, rightLength);
        data = expanded;
        gapEnd = newGapEnd;
    }
}
