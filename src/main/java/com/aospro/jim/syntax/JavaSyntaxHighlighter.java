package com.aospro.jim.syntax;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public final class JavaSyntaxHighlighter implements SyntaxHighlighter {
    private static final Set<String> KEYWORDS = Set.of(
            "abstract", "assert", "boolean", "break", "byte", "case", "catch", "char",
            "class", "const", "continue", "default", "do", "double", "else", "enum",
            "extends", "final", "finally", "float", "for", "if", "implements", "import",
            "instanceof", "int", "interface", "long", "native", "new", "package", "private",
            "protected", "public", "return", "short", "static", "strictfp", "super", "switch",
            "synchronized", "this", "throw", "throws", "transient", "try", "void", "volatile",
            "while", "var", "record", "sealed", "permits", "yield", "true", "false", "null");

    @Override
    public List<SyntaxToken> highlightLine(String line, boolean inBlockComment) {
        List<SyntaxToken> tokens = new ArrayList<>();
        int index = 0;
        int plainStart = 0;
        while (index < line.length()) {
            if (inBlockComment) {
                int end = line.indexOf("*/", index);
                if (end < 0) {
                    add(tokens, plainStart, line.length(), SyntaxKind.COMMENT);
                    return tokens;
                }
                end += 2;
                add(tokens, plainStart, end, SyntaxKind.COMMENT);
                plainStart = end;
                index = end;
                inBlockComment = false;
                continue;
            }
            char character = line.charAt(index);
            if (character == '/' && index + 1 < line.length()
                    && line.charAt(index + 1) == '/') {
                addPlain(tokens, line, plainStart, index);
                tokens.add(new SyntaxToken(index, line.length(), SyntaxKind.COMMENT));
                return tokens;
            }
            if (character == '/' && index + 1 < line.length()
                    && line.charAt(index + 1) == '*') {
                addPlain(tokens, line, plainStart, index);
                int end = line.indexOf("*/", index + 2);
                if (end < 0) {
                    tokens.add(new SyntaxToken(index, line.length(), SyntaxKind.COMMENT));
                    return tokens;
                }
                end += 2;
                tokens.add(new SyntaxToken(index, end, SyntaxKind.COMMENT));
                plainStart = end;
                index = end;
                continue;
            }
            if (character == '"' || character == '\'') {
                addPlain(tokens, line, plainStart, index);
                int end = quotedEnd(line, index, character);
                tokens.add(new SyntaxToken(index, end, SyntaxKind.STRING));
                plainStart = end;
                index = end;
                continue;
            }
            if (Character.isJavaIdentifierStart(character)) {
                int end = index + 1;
                while (end < line.length() && Character.isJavaIdentifierPart(line.charAt(end))) {
                    end++;
                }
                if (KEYWORDS.contains(line.substring(index, end))) {
                    addPlain(tokens, line, plainStart, index);
                    tokens.add(new SyntaxToken(index, end, SyntaxKind.KEYWORD));
                    plainStart = end;
                }
                index = end;
                continue;
            }
            if (Character.isDigit(character)) {
                int end = index + 1;
                while (end < line.length()
                        && (Character.isLetterOrDigit(line.charAt(end))
                        || line.charAt(end) == '_' || line.charAt(end) == '.')) {
                    end++;
                }
                addPlain(tokens, line, plainStart, index);
                tokens.add(new SyntaxToken(index, end, SyntaxKind.NUMBER));
                plainStart = end;
                index = end;
                continue;
            }
            index++;
        }
        addPlain(tokens, line, plainStart, line.length());
        return tokens;
    }

    @Override
    public boolean endsInBlockComment(String line, boolean inBlockComment) {
        int index = 0;
        while (index < line.length()) {
            if (inBlockComment) {
                int end = line.indexOf("*/", index);
                if (end < 0) {
                    return true;
                }
                index = end + 2;
                inBlockComment = false;
            } else {
                char character = line.charAt(index);
                if (character == '"' || character == '\'') {
                    index = quotedEnd(line, index, character);
                } else if (character == '/' && index + 1 < line.length()
                        && line.charAt(index + 1) == '/') {
                    return false;
                } else if (character == '/' && index + 1 < line.length()
                        && line.charAt(index + 1) == '*') {
                    inBlockComment = true;
                    index += 2;
                } else {
                    index++;
                }
            }
        }
        return inBlockComment;
    }

    private static int quotedEnd(String line, int start, char quote) {
        int index = start + 1;
        while (index < line.length()) {
            if (line.charAt(index) == '\\') {
                index = Math.min(line.length(), index + 2);
            } else if (line.charAt(index++) == quote) {
                break;
            }
        }
        return index;
    }

    private static void addPlain(List<SyntaxToken> tokens, String line, int start, int end) {
        add(tokens, start, end, SyntaxKind.PLAIN);
    }

    private static void add(List<SyntaxToken> tokens, int start, int end, SyntaxKind kind) {
        if (start < end) {
            tokens.add(new SyntaxToken(start, end, kind));
        }
    }
}
