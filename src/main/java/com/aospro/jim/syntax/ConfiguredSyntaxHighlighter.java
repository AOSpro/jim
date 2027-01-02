package com.aospro.jim.syntax;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import java.util.Set;
import java.util.stream.Collectors;

public final class ConfiguredSyntaxHighlighter implements SyntaxHighlighter {
    private final Set<String> keywords;
    private final String commentLine;
    private final String stringDelimiters;

    public ConfiguredSyntaxHighlighter(Properties settings) {
        keywords = Arrays.stream(settings.getProperty("keywords", "").split("[,\\s]+"))
                .filter(part -> !part.isEmpty())
                .map(part -> part.toLowerCase(Locale.ROOT))
                .collect(Collectors.toSet());
        commentLine = settings.getProperty("comment_line", "");
        stringDelimiters = settings.getProperty("string_delimiters", "\"");
    }

    @Override
    public List<SyntaxToken> highlightLine(String line, boolean inBlockComment) {
        List<SyntaxToken> tokens = new ArrayList<>();
        int index = 0;
        int plainStart = 0;
        while (index < line.length()) {
            if (!commentLine.isEmpty() && line.startsWith(commentLine, index)) {
                add(tokens, plainStart, index, SyntaxKind.PLAIN);
                tokens.add(new SyntaxToken(index, line.length(), SyntaxKind.COMMENT));
                return tokens;
            }
            if (!stringDelimiters.isEmpty()
                    && stringDelimiters.indexOf(line.charAt(index)) >= 0) {
                char quote = line.charAt(index);
                int end = quotedEnd(line, index, quote);
                add(tokens, plainStart, index, SyntaxKind.PLAIN);
                tokens.add(new SyntaxToken(index, end, SyntaxKind.STRING));
                plainStart = end;
                index = end;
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
                    add(tokens, plainStart, index, SyntaxKind.PLAIN);
                    tokens.add(new SyntaxToken(index, end, SyntaxKind.KEYWORD));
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
                add(tokens, plainStart, index, SyntaxKind.PLAIN);
                tokens.add(new SyntaxToken(index, end, SyntaxKind.NUMBER));
                plainStart = end;
                index = end;
                continue;
            }
            index++;
        }
        add(tokens, plainStart, line.length(), SyntaxKind.PLAIN);
        return tokens;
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

    private static void add(List<SyntaxToken> tokens, int start, int end, SyntaxKind kind) {
        if (start < end) {
            tokens.add(new SyntaxToken(start, end, kind));
        }
    }
}
