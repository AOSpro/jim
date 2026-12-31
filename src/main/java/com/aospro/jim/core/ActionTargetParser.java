package com.aospro.jim.core;

import java.util.Optional;

public final class ActionTargetParser {
    private Character action;
    private String register = "+";
    private final StringBuilder target = new StringBuilder();
    private Character pendingFindDirection;
    private boolean pendingGoto;
    private int stage;
    private Command lastCommand;
    private final StringBuilder legacyLineDigits = new StringBuilder();

    public void begin(char candidate, long nowNanos, int timeoutMillis) {
        if (!isAction(candidate)) {
            discard();
            return;
        }
        action = candidate;
        register = "+";
        target.setLength(0);
        pendingFindDirection = null;
        pendingGoto = false;
        stage = 1;
        lastCommand = null;
        legacyLineDigits.setLength(0);
    }

    public Optional<Command> accept(char value, long nowNanos) {
        if (action == null) {
            return Optional.empty();
        }
        if (stage == 1) {
            if (value >= '0' && value <= '9') {
                register = String.valueOf(value);
                legacyLineDigits.setLength(0);
                legacyLineDigits.append(value);
                stage = 2;
                return Optional.empty();
            }
            if (value == '+') {
                register = "+";
                stage = 2;
                return Optional.empty();
            }
            stage = 2;
        }
        if (stage == 2) {
            if (value >= '0' && value <= '9') {
                legacyLineDigits.append(value);
                return Optional.empty();
            }
            if (value == 'w' || value == 'W' || value == 'l'
                    || value == 'b' || value == 'B') {
                return complete(String.valueOf(value));
            }
            if (value == 'f' || value == 'F') {
                pendingFindDirection = value;
                stage = 3;
                return Optional.empty();
            }
            if (value == 'g') {
                pendingGoto = true;
                target.setLength(0);
                target.append('g');
                stage = 4;
                return Optional.empty();
            }
        } else if (stage == 3) {
            return complete(pendingFindDirection + String.valueOf(value));
        } else if (stage == 4) {
            if (value >= '0' && value <= '9') {
                target.append(value);
                return Optional.empty();
            }
            discard();
        }
        discard();
        return Optional.empty();
    }

    public Optional<Command> finishTarget() {
        if (pendingGoto && target.length() > 1) {
            return complete(target.toString());
        }
        discard();
        return Optional.empty();
    }

    public Optional<Command> expire(long nowNanos) {
        return Optional.empty();
    }

    public void discard() {
        action = null;
        register = "+";
        target.setLength(0);
        pendingFindDirection = null;
        pendingGoto = false;
        stage = 0;
        lastCommand = null;
        legacyLineDigits.setLength(0);
    }

    public Character getAction() {
        return action;
    }

    public boolean isPending() {
        return action != null;
    }

    private Optional<Command> complete(String value) {
        lastCommand = new Command(action, value, register, Character.isUpperCase(action));
        Command command = lastCommand;
        discard();
        return Optional.of(command);
    }

    private static boolean isAction(char value) {
        return value == 'd' || value == 'D' || value == 'c' || value == 'C'
                || value == 'x' || value == 'X' || value == 'p' || value == 'P';
    }

    public record Command(char action, String target, String register, boolean before) {
        public Command(char action, String target) {
            this(action, target, "+", Character.isUpperCase(action));
        }

        public char getAction() {
            return action;
        }

        public String getTarget() {
            return target;
        }

        public String getRegister() {
            return register;
        }

        public boolean isBefore() {
            return before;
        }
    }
}
