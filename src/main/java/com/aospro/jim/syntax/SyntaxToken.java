package com.aospro.jim.syntax;

public record SyntaxToken(int start, int end, SyntaxKind kind) {
    public SyntaxToken {
        if (start < 0 || end < start) {
            throw new IllegalArgumentException("Invalid syntax token");
        }
    }
}
