package com.gymcrm.api.logging;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SensitiveDataMaskerTest {

    @Test
    void masksEveryPasswordField() {
        String masked = SensitiveDataMasker.mask(
                "{\"username\":\"a\",\"password\":\"s3cret\",\"oldPassword\": \"old\",\"newPassword\":\"new\"}");

        assertEquals("{\"username\":\"a\",\"password\":\"***\",\"oldPassword\": \"***\",\"newPassword\":\"***\"}",
                masked);
    }

    @Test
    void masksValuesWithEscapedQuotes() {
        String masked = SensitiveDataMasker.mask("{\"password\":\"ab\\\"cd\"}");

        assertFalse(masked.contains("ab"));
        assertTrue(masked.contains("***"));
    }

    @Test
    void leavesOtherFieldsAndCollapsesWhitespace() {
        assertEquals("{ \"firstName\": \"Nino\" }", SensitiveDataMasker.mask("{\n  \"firstName\": \"Nino\"\n}"));
    }

    @Test
    void nullAndBlankBodiesBecomeEmpty() {
        assertEquals("", SensitiveDataMasker.mask(null));
        assertEquals("", SensitiveDataMasker.mask("   "));
    }

    @Test
    void longBodiesAreTruncated() {
        String truncated = SensitiveDataMasker.maskAndTruncate("x".repeat(50), 10);

        assertEquals("xxxxxxxxxx...", truncated);
        assertEquals("short", SensitiveDataMasker.maskAndTruncate("short", 10));
    }

    @Test
    void masksDateOfBirthAndAddress() {
        String masked = SensitiveDataMasker.mask("{\"dateOfBirth\":\"1995-04-12\",\"address\":\"Tbilisi\"}");

        assertEquals("{\"dateOfBirth\":\"***\",\"address\":\"***\"}", masked);
    }

    @Test
    void masksAValueCutOffBeforeItsClosingQuote() {
        assertFalse(SensitiveDataMasker.mask("{\"password\":\"s3cret").contains("s3cret"));
        assertFalse(SensitiveDataMasker.mask("{\"address\":\"Tbilisi\\").contains("Tbilisi"));
    }
}
