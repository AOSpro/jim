package com.aospro.jim.syntax;

import java.util.List;

public interface SyntaxHighlighter {
    List<SyntaxToken> highlightLine(String line, boolean inBlockComment);

    default boolean endsInBlockComment(String line, boolean inBlockComment) {
        return inBlockComment;
    }
}
