package com.aospro.jim.core;

import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ActionTargetParserTest {
    @Test
    void acceptsEachActionWithLineAndBeforeTargets() {
        for (char action : new char[]{'d', 'c', 'p'}) {
            for (char target : new char[]{'l', 'b'}) {
                ActionTargetParser parser = new ActionTargetParser();
                parser.begin(action, 1_000, 200);

                assertEquals(Optional.of(new ActionTargetParser.Command(
                        action, String.valueOf(target))), parser.accept(target, 2_000));
                assertFalse(parser.isPending());
            }
        }
    }

    @Test
    void completesNumericTargetAtTimeout() {
        ActionTargetParser parser = new ActionTargetParser();
        parser.begin('d', 1_000, 200);
        assertTrue(parser.accept('1', 2_000).isEmpty());
        assertTrue(parser.accept('2', 3_000).isEmpty());
        assertTrue(parser.accept('0', 4_000).isEmpty());

        assertEquals(Optional.of(new ActionTargetParser.Command('d', "120")),
                parser.expire(200_001_000));
        assertFalse(parser.isPending());
    }

    @Test
    void invalidTargetAndMissingTargetAreDiscardedWithoutACommand() {
        ActionTargetParser parser = new ActionTargetParser();
        parser.begin('c', 1_000, 200);
        assertTrue(parser.accept('w', 2_000).isEmpty());
        assertFalse(parser.isPending());

        parser.begin('p', 1_000, 200);
        assertTrue(parser.expire(201_000_999).isEmpty());
        assertFalse(parser.isPending());
    }

    @Test
    void rejectsExpiredTargetAndInvalidLineNumber() {
        ActionTargetParser parser = new ActionTargetParser();
        parser.begin('d', 1_000, 200);
        assertTrue(parser.accept('l', 201_001_000).isEmpty());

        parser.begin('d', 1_000, 200);
        parser.accept('0', 2_000);
        assertTrue(parser.expire(201_000_000).isEmpty());
    }
}
