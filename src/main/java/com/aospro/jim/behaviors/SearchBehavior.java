package com.aospro.jim.behaviors;

import com.aospro.jim.buffer.TextBuffer;

public final class SearchBehavior {
    private SearchBehavior() {
    }

    public record SubstituteResult(
            String text,
            String statusMessage,
            boolean changed) {
    }

    public static SubstituteResult substitute(
            TextBuffer buffer,
            int cursorRow,
            boolean wholeBuffer,
            String expression) {
        if (!expression.startsWith("/")) {
            return new SubstituteResult(buffer.getLogicalText(),
                    "Usage: :s/old/new/[g] or :%s/old/new/[g]", false);
        }
        int separator = expression.indexOf('/', 1);
        int end = separator < 0 ? -1 : expression.indexOf('/', separator + 1);
        String oldText = separator < 0 ? "" : expression.substring(1, separator);
        String newText = separator < 0 ? ""
                : expression.substring(separator + 1, end < 0 ? expression.length() : end);
        String flags = end < 0 ? "" : expression.substring(end + 1);
        if (separator < 0 || oldText.isEmpty()
                || (!flags.isEmpty() && !flags.equals("g"))) {
            return new SubstituteResult(buffer.getLogicalText(),
                    "Usage: :s/old/new/[g] or :%s/old/new/[g]", false);
        }

        String original = wholeBuffer
                ? buffer.getLogicalText()
                : buffer.getLine(cursorRow);
        String updated;
        if (flags.equals("g")) {
            updated = original.replace(oldText, newText);
        } else {
            int match = original.indexOf(oldText);
            updated = match < 0
                    ? original
                    : original.substring(0, match) + newText
                    + original.substring(match + oldText.length());
        }
        if (original.equals(updated)) {
            return new SubstituteResult(buffer.getLogicalText(),
                    "Pattern not found: " + oldText, false);
        }

        if (wholeBuffer) {
            return new SubstituteResult(updated,
                    "Substituted " + oldText, true);
        }
        String fullText = buffer.getLogicalText();
        int start = buffer.offsetAt(cursorRow, 0);
        int endOffset = start + original.length();
        String updatedText = fullText.substring(0, start) + updated
                + fullText.substring(endOffset);
        return new SubstituteResult(updatedText, "Substituted " + oldText, true);
    }
}
