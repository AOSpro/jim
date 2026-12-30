package com.aospro.jim.io;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

public final class SystemClipboard implements ClipboardAccess {
    @Override
    public boolean write(String value) {
        String os = System.getProperty("os.name", "").toLowerCase();
        String[] command = os.contains("mac")
                ? new String[]{"pbcopy"}
                : new String[]{"xclip", "-selection", "clipboard"};
        if (runWrite(command, value)) {
            return true;
        }
        if (!os.contains("mac") && runWrite(new String[]{"xsel", "--clipboard", "--input"}, value)) {
            return true;
        }
        // OSC 52 and platform clipboard utilities are not universally available; keep
        // the internal registers usable and report the unavailable system clipboard to the user.
        return false;
    }

    @Override
    public Optional<String> read() {
        String os = System.getProperty("os.name", "").toLowerCase();
        String[] command = os.contains("mac")
                ? new String[]{"pbpaste"}
                : new String[]{"xclip", "-selection", "clipboard", "-o"};
        Optional<String> result = runRead(command);
        if (result.isPresent() || os.contains("mac")) {
            return result;
        }
        return runRead(new String[]{"xsel", "--clipboard", "--output"});
    }

    private static boolean runWrite(String[] command, String value) {
        try {
            Process process = new ProcessBuilder(command).start();
            try (var output = process.getOutputStream()) {
                output.write(value.getBytes(StandardCharsets.UTF_8));
            }
            return process.waitFor(1, TimeUnit.SECONDS) && process.exitValue() == 0;
        } catch (IOException e) {
            return false;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    private static Optional<String> runRead(String[] command) {
        try {
            Process process = new ProcessBuilder(command).start();
            byte[] data = process.getInputStream().readAllBytes();
            if (process.waitFor(1, TimeUnit.SECONDS) && process.exitValue() == 0) {
                return Optional.of(new String(data, StandardCharsets.UTF_8));
            }
        } catch (IOException e) {
            return Optional.empty();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        return Optional.empty();
    }
}
