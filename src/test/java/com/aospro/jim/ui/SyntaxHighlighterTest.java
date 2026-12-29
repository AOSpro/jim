package com.aospro.jim.ui;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SyntaxHighlighterTest {
    @Test
    void tracksMultilineCommentsButIgnoresCommentMarkersInStrings() {
        assertFalse(SyntaxHighlighter.endsInBlockComment("String s = \"/*\";", false));
        assertTrue(SyntaxHighlighter.endsInBlockComment("/* comment", false));
        assertFalse(SyntaxHighlighter.endsInBlockComment("still */ code", true));
    }
}
