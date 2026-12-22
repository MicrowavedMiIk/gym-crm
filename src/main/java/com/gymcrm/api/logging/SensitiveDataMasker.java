package com.gymcrm.api.logging;

import java.util.regex.Pattern;

public final class SensitiveDataMasker {

    private static final Pattern SENSITIVE_FIELD = Pattern.compile(
            "(\"(?:password|oldPassword|newPassword|dateOfBirth|address)\"\\s*:\\s*)\"(?:[^\"\\\\]++|\\\\.)*+(?:\"|\\\\?$)",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern WHITESPACE = Pattern.compile("\\s+");

    private SensitiveDataMasker() {
    }

    public static String mask(String body) {
        if (body == null || body.isBlank()) {
            return "";
        }
        String masked = SENSITIVE_FIELD.matcher(body).replaceAll("$1\"***\"");
        return WHITESPACE.matcher(masked).replaceAll(" ").trim();
    }

    public static String maskAndTruncate(String body, int maxLength) {
        String masked = mask(body);
        return masked.length() <= maxLength ? masked : masked.substring(0, maxLength) + "...";
    }
}
