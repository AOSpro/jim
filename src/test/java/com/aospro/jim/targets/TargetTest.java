package com.aospro.jim.targets;

import com.aospro.jim.buffer.TextBuffer;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TargetTest {
    @Test
    void lineTargetUsesExclusiveLineBounds() {
        TextBuffer buffer = new TextBuffer();
        buffer.setLogicalText("alpha\nbeta");

        TextRange range = new LineTarget().resolve(buffer, 1, 2);

        assertEquals(new TextRange(6, 10), range);
    }

    @Test
    void registryResolvesWordTarget() {
        TextBuffer buffer = new TextBuffer();
        buffer.setLogicalText("one two");

        TextRange range = new TargetRegistry()
                .resolve("w", buffer, 0, 0)
                .orElseThrow();

        assertEquals(new TextRange(0, 3), range);
    }

    @Test
    void charSearchTargetIncludesFoundCharacter() {
        TextBuffer buffer = new TextBuffer();
        buffer.setLogicalText("abcde");

        TextRange range = new CharSearchTarget('d', true).resolve(buffer, 0, 1);

        assertEquals(new TextRange(1, 4), range);
    }
}
