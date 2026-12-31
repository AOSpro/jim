package com.aospro.jim.ui;

import com.googlecode.lanterna.TextColor;
import com.googlecode.lanterna.graphics.TextGraphics;

import java.util.Arrays;
import java.util.Locale;
import java.util.Properties;
import java.util.Set;

final class SyntaxHighlighter {
    private static final Set<String> KEYWORDS = Set.of(
            "abstract", "assert", "boolean", "break", "byte", "case", "catch", "char",
            "class", "const", "continue", "default", "do", "double", "else", "enum",
            "extends", "final", "finally", "float", "for", "if", "implements", "import",
            "instanceof", "int", "interface", "long", "native", "new", "package", "private",
            "protected", "public", "return", "short", "static", "strictfp", "super", "switch",
            "synchronized", "this", "throw", "throws", "transient", "try", "void", "volatile",
            "while", "var", "record", "sealed", "permits", "yield", "true", "false", "null");

    private SyntaxHighlighter() {
    }

    static boolean drawConfiguredLine(TextGraphics graphics, int x, int y, String line,
                                      boolean inBlockComment, Properties settings) {
        Set<String> keywords = parseList(settings.getProperty("keywords", ""));
        String commentLine = settings.getProperty("comment_line", "");
        String delimiters = settings.getProperty("string_delimiters", "\"");
        int index = 0;
        int plainStart = 0;
        while (index < line.length()) {
            if (!commentLine.isEmpty() && line.startsWith(commentLine, index)) {
                draw(graphics, x, y, line, plainStart, index, TextColor.ANSI.WHITE);
                draw(graphics, x, y, line, index, line.length(), TextColor.ANSI.GREEN);
                return false;
            }
            if (!delimiters.isEmpty() && delimiters.indexOf(line.charAt(index)) >= 0) {
                char quote = line.charAt(index);
                int end = quotedEnd(line, index, quote);
                draw(graphics, x, y, line, plainStart, index, TextColor.ANSI.WHITE);
                draw(graphics, x, y, line, index, end, TextColor.ANSI.YELLOW);
                index = end;
                plainStart = end;
                continue;
            }
            if (Character.isJavaIdentifierStart(line.charAt(index))) {
                int end = index + 1;
                while (end < line.length()
                        && Character.isJavaIdentifierPart(line.charAt(end))) {
                    end++;
                }
                String word = line.substring(index, end);
                if (keywords.contains(word.toLowerCase(Locale.ROOT))) {
                    draw(graphics, x, y, line, plainStart, index, TextColor.ANSI.WHITE);
                    draw(graphics, x, y, line, index, end, TextColor.ANSI.CYAN);
                    plainStart = end;
                }
                index = end;
                continue;
            }
            if (Character.isDigit(line.charAt(index))) {
                int end = index + 1;
                while (end < line.length()
                        && (Character.isLetterOrDigit(line.charAt(end))
                        || line.charAt(end) == '_')) {
                    end++;
                }
                draw(graphics, x, y, line, plainStart, index, TextColor.ANSI.WHITE);
                draw(graphics, x, y, line, index, end, TextColor.ANSI.MAGENTA);
                plainStart = end;
                index = end;
                continue;
            }
            index++;
        }
        draw(graphics, x, y, line, plainStart, line.length(), TextColor.ANSI.WHITE);
        return inBlockComment;
    }

    private static Set<String> parseList(String value) {
        return Arrays.stream(value.split("[,\\s]+"))
                .filter(part -> !part.isEmpty())
                .map(part -> part.toLowerCase(Locale.ROOT))
                .collect(java.util.stream.Collectors.toSet());
    }

    static boolean drawJavaLine(TextGraphics graphics, int x, int y, String line,
                                boolean inBlockComment) {
        int index = 0;
        int plainStart = 0;
        while (index < line.length()) {
            if (inBlockComment) {
                int start = index;
                int end = line.indexOf("*/", index);
                if (end < 0) {
                    draw(graphics, x, y, line, plainStart, start, TextColor.ANSI.WHITE);
                    draw(graphics, x, y, line, start, line.length(), TextColor.ANSI.GREEN);
                    return true;
                }
                index = end + 2;
                draw(graphics, x, y, line, plainStart, start, TextColor.ANSI.WHITE);
                draw(graphics, x, y, line, start, index, TextColor.ANSI.GREEN);
                plainStart = index;
                inBlockComment = false;
                continue;
            }

            char character = line.charAt(index);
            if (character == '/' && index + 1 < line.length()
                    && line.charAt(index + 1) == '/') {
                draw(graphics, x, y, line, plainStart, index, TextColor.ANSI.WHITE);
                draw(graphics, x, y, line, index, line.length(), TextColor.ANSI.GREEN);
                return false;
            }
            if (character == '/' && index + 1 < line.length()
                    && line.charAt(index + 1) == '*') {
                draw(graphics, x, y, line, plainStart, index, TextColor.ANSI.WHITE);
                int commentStart = index;
                int end = line.indexOf("*/", index + 2);
                if (end < 0) {
                    draw(graphics, x, y, line, index, line.length(), TextColor.ANSI.GREEN);
                    return true;
                }
                index = end + 2;
                draw(graphics, x, y, line, commentStart, index, TextColor.ANSI.GREEN);
                plainStart = index;
                continue;
            }
            if (character == '"' || character == '\'') {
                int end = quotedEnd(line, index, character);
                draw(graphics, x, y, line, plainStart, index, TextColor.ANSI.WHITE);
                draw(graphics, x, y, line, index, end, TextColor.ANSI.YELLOW);
                index = end;
                plainStart = end;
                continue;
            }
            if (Character.isJavaIdentifierStart(character)) {
                int end = index + 1;
                while (end < line.length() && Character.isJavaIdentifierPart(line.charAt(end))) {
                    end++;
                }
                if (KEYWORDS.contains(line.substring(index, end))) {
                    draw(graphics, x, y, line, plainStart, index, TextColor.ANSI.WHITE);
                    draw(graphics, x, y, line, index, end, TextColor.ANSI.CYAN);
                    plainStart = end;
                }
                index = end;
                continue;
            }
            if (Character.isDigit(character)) {
                int end = index + 1;
                while (end < line.length()
                        && (Character.isLetterOrDigit(line.charAt(end)) || line.charAt(end) == '_'
                        || line.charAt(end) == '.')) {
                    end++;
                }
                draw(graphics, x, y, line, plainStart, index, TextColor.ANSI.WHITE);
                draw(graphics, x, y, line, index, end, TextColor.ANSI.MAGENTA);
                plainStart = end;
                index = end;
                continue;
            }
            index++;
        }
        draw(graphics, x, y, line, plainStart, line.length(), TextColor.ANSI.WHITE);
        return inBlockComment;
    }

    static boolean endsInBlockComment(String line, boolean inBlockComment) {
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

    private static void draw(TextGraphics graphics, int x, int y, String line, int start, int end,
                             TextColor color) {
        if (start < end) {
            graphics.setForegroundColor(color);
            graphics.putString(x + start, y, line.substring(start, end));
        }
    }
}
