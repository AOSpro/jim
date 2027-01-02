package com.aospro.jim.targets;

import com.aospro.jim.buffer.TextBuffer;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public final class TargetRegistry {
    private final Map<String, Target> targets = new ConcurrentHashMap<>();

    public TargetRegistry() {
        register("l", new LineTarget());
        register("w", new WordTarget(false));
    }

    public void register(String key, Target target) {
        targets.put(key, target);
    }

    public Optional<Target> get(String key) {
        return Optional.ofNullable(targets.get(key));
    }

    public Optional<TextRange> resolve(
            String key,
            TextBuffer buffer,
            int cursorRow,
            int cursorColumn) {
        Target target = targets.get(key);
        if (target == null && key.length() == 2
                && (key.charAt(0) == 'f' || key.charAt(0) == 'F')) {
            target = new CharSearchTarget(
                    key.charAt(1), key.charAt(0) == 'f');
        }
        return target == null
                ? Optional.empty()
                : Optional.of(target.resolve(buffer, cursorRow, cursorColumn));
    }
}
