package com.wissen.product.web;

import java.text.Normalizer;
import java.util.Locale;
import java.util.Optional;

/** The one way to clean a text that people type and to make the key that compares it. */
public final class CleanText {

    private CleanText() {
    }

    /**
     * The text without the white space around it, non-breaking spaces included, and in NFC,
     * so that one accented letter is always stored the same way. Null counts as empty.
     * Gives nothing when a character that nobody can see is left in it.
     */
    public static Optional<String> of(String typed) {
        if (typed == null) {
            return Optional.of("");
        }
        int start = 0;
        int end = typed.length();
        while (start < end && isSpace(typed.charAt(start))) {
            start++;
        }
        while (end > start && isSpace(typed.charAt(end - 1))) {
            end--;
        }
        String text = Normalizer.normalize(typed.substring(start, end), Normalizer.Form.NFC);
        return text.codePoints().anyMatch(CleanText::isHidden) ? Optional.empty() : Optional.of(text);
    }

    /** Two texts with the same key count as the same. Takes a cleaned text. */
    public static String key(String clean) {
        return clean.toLowerCase(Locale.ROOT);
    }

    private static boolean isSpace(char c) {
        return Character.isWhitespace(c) || Character.isSpaceChar(c);
    }

    // Controls, invisible format characters, line breaks and halves of a character.
    private static boolean isHidden(int c) {
        return switch (Character.getType(c)) {
            case Character.CONTROL, Character.FORMAT, Character.LINE_SEPARATOR,
                    Character.PARAGRAPH_SEPARATOR, Character.SURROGATE -> true;
            default -> false;
        };
    }
}
