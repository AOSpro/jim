package com.aospro.jim.io;

import java.util.Optional;

public interface ClipboardAccess {
    boolean write(String value);

    Optional<String> read();
}
