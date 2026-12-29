package com.aospro.jim.core;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

public final class KeyBindings {
    private final Map<Character, Action> normalBindings;

    public KeyBindings() {
        normalBindings = defaults();
    }

    private KeyBindings(Map<Character, Action> bindings) {
        normalBindings = Map.copyOf(bindings);
    }

    public static KeyBindings load(Path path) throws IOException {
        Map<Character, Action> bindings = defaults();
        if (!Files.exists(path)) {
            return new KeyBindings(bindings);
        }

        Properties properties = new Properties();
        try (var reader = Files.newBufferedReader(path)) {
            properties.load(reader);
        }
        for (String key : properties.stringPropertyNames()) {
            if (!key.startsWith("normal.") || key.length() != "normal.".length() + 1) {
                throw new IOException("Invalid key binding: " + key);
            }
            char character = key.charAt(key.length() - 1);
            try {
                bindings.put(character, Action.valueOf(
                        properties.getProperty(key).trim().toUpperCase().replace('-', '_')));
            } catch (IllegalArgumentException e) {
                throw new IOException("Invalid action for key binding " + key, e);
            }
        }
        return new KeyBindings(bindings);
    }

    Action actionFor(char character) {
        return normalBindings.get(character);
    }

    private static Map<Character, Action> defaults() {
        Map<Character, Action> bindings = new HashMap<>();
        bindings.put('h', Action.LEFT);
        bindings.put('j', Action.DOWN);
        bindings.put('k', Action.UP);
        bindings.put('l', Action.RIGHT);
        bindings.put('i', Action.INSERT);
        bindings.put(':', Action.COMMAND);
        bindings.put('u', Action.UNDO);
        bindings.put('x', Action.DELETE_CHARACTER);
        bindings.put('0', Action.LINE_START);
        bindings.put('$', Action.LINE_END);
        bindings.put('w', Action.NEXT_WORD);
        bindings.put('b', Action.PREVIOUS_WORD);
        bindings.put('e', Action.END_WORD);
        bindings.put('d', Action.DELETE_OPERATOR);
        bindings.put('g', Action.G_PREFIX);
        bindings.put('G', Action.LAST_LINE);
        bindings.put('n', Action.NEXT_MATCH);
        bindings.put('N', Action.PREVIOUS_MATCH);
        return bindings;
    }

    enum Action {
        LEFT,
        DOWN,
        UP,
        RIGHT,
        INSERT,
        COMMAND,
        UNDO,
        REDO,
        DELETE_CHARACTER,
        LINE_START,
        LINE_END,
        NEXT_WORD,
        PREVIOUS_WORD,
        END_WORD,
        DELETE_OPERATOR,
        G_PREFIX,
        LAST_LINE,
        NEXT_MATCH,
        PREVIOUS_MATCH
    }
}
