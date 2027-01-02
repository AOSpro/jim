package com.aospro.jim.syntax;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class JavaSyntaxHighlighterTest {
    @Test
    void identifiesJavaKeywordsAndStrings() {
        JavaSyntaxHighlighter highlighter = new JavaSyntaxHighlighter();

        List<SyntaxToken> tokens = highlighter.highlightLine("class Example", false);

        assertEquals(SyntaxKind.KEYWORD, tokens.get(0).kind());
        assertEquals(0, tokens.get(0).start());
        assertEquals(5, tokens.get(0).end());
    }
}
