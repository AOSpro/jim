package com.aospro.jim.core;

import com.aospro.jim.actions.ActionTargetParser;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ActionTargetParserTest {
    @Test
    void acceptsEachActionWithLineAndBeforeTargets() {
        for (char action : new char[]{'d', 'c', 'p'}) {
            for (char target : new char[]{'l', 'w'}) {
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
        assertTrue(parser.accept('g', 2_000).isEmpty());
        assertTrue(parser.accept('1', 3_000).isEmpty());
        assertTrue(parser.accept('2', 4_000).isEmpty());
        assertTrue(parser.accept('0', 5_000).isEmpty());

        assertEquals(Optional.of(new ActionTargetParser.Command(
                        'd', "g120", "+", false)),
                parser.finishTarget());
        assertFalse(parser.isPending());
    }

    @Test
    void invalidTargetAndMissingTargetAreDiscardedWithoutACommand() {
        ActionTargetParser parser = new ActionTargetParser();
        parser.begin('c', 1_000, 200);
        assertEquals(Optional.of(new ActionTargetParser.Command(
                        'c', "w", "+", false)),
                parser.accept('w', 2_000));
        assertFalse(parser.isPending());

        parser.begin('p', 1_000, 200);
        assertTrue(parser.expire(201_000_999).isEmpty());
        assertFalse(parser.isPending());
    }

    @Test
    void completesPlainNumericLineTarget() {
        ActionTargetParser parser = new ActionTargetParser();
        parser.begin('d', 1_000, 200);
        assertTrue(parser.accept('2', 2_000).isEmpty());

        assertEquals(Optional.of(new ActionTargetParser.Command(
                        'd', "2", "+", false)),
                parser.finishTarget());
        assertFalse(parser.isPending());
    }

    @Test
    void rejectsExpiredTargetAndInvalidLineNumber() {
        ActionTargetParser parser = new ActionTargetParser();
        parser.begin('d', 1_000, 200);
        assertEquals(Optional.of(new ActionTargetParser.Command(
                        'd', "l", "+", false)),
                parser.accept('l', 201_001_000));

        parser.begin('d', 1_000, 200);
        parser.accept('g', 2_000);
        parser.accept('0', 3_000);
        assertTrue(parser.finishTarget().isPresent());
    }
}
