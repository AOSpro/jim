package com.aospro.jim.io;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Optional;

public final class ClipboardRegisters {
    private final Path path;
    private final String[] numbered = new String[10];
    private final ClipboardAccess systemClipboard;

    public ClipboardRegisters(Path path, ClipboardAccess systemClipboard) throws IOException {
        this(path, systemClipboard, true);
    }

    private ClipboardRegisters(Path path, ClipboardAccess systemClipboard, boolean loadFromDisk)
            throws IOException {
        this.path = path;
        this.systemClipboard = systemClipboard;
        if (loadFromDisk) {
            load();
        }
    }

    public static ClipboardRegisters inMemory() {
        try {
            return new ClipboardRegisters(null, null, false);
        } catch (IOException e) {
            throw new IllegalStateException("In-memory registers cannot fail to load", e);
        }
    }

    public String get(String register) {
        if ("+".equals(register)) {
            return systemClipboard == null ? "" : systemClipboard.read().orElse("");
        }
        int index = numberedIndex(register);
        return numbered[index] == null ? "" : numbered[index];
    }

    public boolean setSystemClipboard(String value) {
        return systemClipboard != null && systemClipboard.write(value);
    }

    public void set(String register, String value) {
        if ("+".equals(register)) {
            setSystemClipboard(value);
            return;
        }
        numbered[numberedIndex(register)] = value;
    }

    public void saveRegister(String register, String value) throws IOException {
        set(register, value);
        save();
    }

    public boolean setLatest(String value) throws IOException {
        for (int index = 9; index > 1; index--) {
            numbered[index] = numbered[index - 1];
        }
        numbered[1] = numbered[0];
        numbered[0] = value;
        save();
        return systemClipboard != null && systemClipboard.write(value);
    }

    public void persist() throws IOException {
        save();
    }

    private void load() throws IOException {
        if (path == null || Files.notExists(path)) {
            return;
        }
        List<String> lines = Files.readAllLines(path, StandardCharsets.UTF_8);
        for (String line : lines) {
            int equals = line.indexOf('=');
            if (equals != 1 || line.charAt(0) < '0' || line.charAt(0) > '9') {
                throw new IOException("Invalid clipboard register entry in " + path);
            }
            try {
                numbered[line.charAt(0) - '0'] = new String(
                        Base64.getDecoder().decode(line.substring(2)), StandardCharsets.UTF_8);
            } catch (IllegalArgumentException e) {
                throw new IOException("Invalid clipboard register encoding in " + path, e);
            }
        }
    }

    private void save() throws IOException {
        if (path == null) {
            return;
        }
        List<String> lines = new ArrayList<>();
        for (int index = 0; index <= 9; index++) {
            if (numbered[index] != null) {
                String encoded = Base64.getEncoder().encodeToString(
                        numbered[index].getBytes(StandardCharsets.UTF_8));
                lines.add(index + "=" + encoded);
            }
        }
        Files.write(path, lines, StandardCharsets.UTF_8);
    }

    private static int numberedIndex(String register) {
        if (register == null || register.length() != 1
                || register.charAt(0) < '0' || register.charAt(0) > '9') {
            throw new IllegalArgumentException("Unknown register: " + register);
        }
        return register.charAt(0) - '0';
    }
}
