package com.example.webfootware;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import com.example.webfootware.controller.FeedbackMessageSanitizer;
import org.junit.jupiter.api.Test;

class FeedbackMessageSanitizerTest {

    @Test
    void preservesBusinessMessages() {
        assertEquals("Requested quantity exceeds available stock.",
                FeedbackMessageSanitizer.sanitize(
                        "Requested quantity exceeds available stock.", "Fallback"));
    }

    @Test
    void translatesDuplicateSkuDetails() {
        assertEquals("A product variant with this SKU already exists.",
                FeedbackMessageSanitizer.sanitize(
                        "Violation of UNIQUE KEY constraint for SKU", "Fallback"));
    }

    @Test
    void removesSqlAndPathDetails() {
        String result = FeedbackMessageSanitizer.sanitize(
                "SQLServerException in C:\\inventory\\Service.java:42", "Unable to save the record.");
        assertEquals("Unable to save the record.", result);
        assertFalse(result.contains("SQL"));
    }
}
