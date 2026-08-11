package com.example.webfootware.controller;

import java.util.Locale;
import java.util.regex.Pattern;

public final class FeedbackMessageSanitizer {

    private static final Pattern TECHNICAL_DETAIL = Pattern.compile(
            "(?i)(sql(server)?|jdbc|hibernate|constraint|foreign key|unique key|duplicate key|"
                    + "insert into|update .* set|delete from|select .* from|table ['\\[]|column ['\\[]|"
                    + "com\\.[a-z0-9_.]+exception|org\\.[a-z0-9_.]+exception|java\\.[a-z0-9_.]+exception|"
                    + "stack trace|\\.java:\\d+|[a-z]:\\\\|/home/|/var/|syntax error)");

    private FeedbackMessageSanitizer() {
    }

    public static String sanitize(Object value, String fallback) {
        if (!(value instanceof String message) || message.isBlank()) {
            return fallback;
        }
        String trimmed = message.strip();
        String lower = trimmed.toLowerCase(Locale.ROOT);
        if (lower.contains("sku") && (lower.contains("duplicate") || lower.contains("unique"))) {
            return "A product variant with this SKU already exists.";
        }
        if (lower.contains("barcode") && (lower.contains("duplicate") || lower.contains("unique"))) {
            return "A product variant with this barcode already exists.";
        }
        if (lower.contains("delete") && (lower.contains("reference") || lower.contains("constraint"))) {
            return "This record cannot be deleted because it is linked to existing records.";
        }
        if (TECHNICAL_DETAIL.matcher(trimmed).find()) {
            return fallback;
        }
        return trimmed.length() > 500 ? trimmed.substring(0, 497) + "..." : trimmed;
    }
}
