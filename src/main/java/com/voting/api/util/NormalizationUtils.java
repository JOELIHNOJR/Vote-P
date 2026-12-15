package com.voting.api.util;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Utility methods for normalizing person names and emails consistently.
 */
public final class NormalizationUtils {

    private static final Pattern DIACRITICS = Pattern.compile("\\p{InCombiningDiacriticalMarks}+");
    private static final Pattern MULTIPLE_SPACES = Pattern.compile("\\s+");

    private NormalizationUtils() {
    }

    /**
     * Normalizes a person name for cross-role comparison:
     * trims, collapses internal whitespace, removes diacritics, and lowercases.
     */
    public static String normalizeName(String rawName) {
        if (rawName == null) {
            return "";
        }
        String collapsed = MULTIPLE_SPACES.matcher(rawName.trim()).replaceAll(" ");
        String decomposed = Normalizer.normalize(collapsed, Normalizer.Form.NFD);
        return DIACRITICS.matcher(decomposed).replaceAll("").toLowerCase(Locale.ROOT);
    }

    /**
     * Normalizes an email address by trimming and lowercasing.
     */
    public static String normalizeEmail(String rawEmail) {
        if (rawEmail == null) {
            return "";
        }
        return rawEmail.trim().toLowerCase(Locale.ROOT);
    }
}
