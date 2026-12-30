package com.aospro.jim.core;

import java.util.Optional;

public final class ActionTargetParser {
    private Character action;
    private long deadlineNanos;
    private final StringBuilder digits = new StringBuilder();

    public void begin(char candidate, long nowNanos, int timeoutMillis) {
        if (!isAction(candidate)) {
            discard();
            return;
        }
        action = candidate;
        deadlineNanos = nowNanos + timeoutMillis * 1_000_000L;
        digits.setLength(0);
    }

    public Optional<Command> accept(char target, long nowNanos) {
        if (action == null || nowNanos >= deadlineNanos) {
            discard();
            return Optional.empty();
        }
        if (target >= '0' && target <= '9') {
            digits.append(target);
            return Optional.empty();
        }
        if ((target == 'l' || target == 'b') && digits.isEmpty()) {
            Command command = new Command(action, String.valueOf(target));
            discard();
            return Optional.of(command);
        }
        discard();
        return Optional.empty();
    }

    public Optional<Command> expire(long nowNanos) {
        if (action == null || nowNanos < deadlineNanos) {
            return Optional.empty();
        }
        if (!digits.isEmpty()) {
            try {
                int line = Integer.parseInt(digits.toString());
                if (line > 0) {
                    Command command = new Command(action, digits.toString());
                    discard();
                    return Optional.of(command);
                }
            } catch (NumberFormatException ignored) {
                // An invalid or overflowing line target is discarded silently.
            }
        }
        discard();
        return Optional.empty();
    }

    public void discard() {
        action = null;
        digits.setLength(0);
        deadlineNanos = 0;
    }

    public Character getAction() {
        return action;
    }

    public boolean isPending() {
        return action != null;
    }

    private static boolean isAction(char value) {
        return value == 'd' || value == 'c' || value == 'p';
    }

    public record Command(char action, String target) {
    }
}
