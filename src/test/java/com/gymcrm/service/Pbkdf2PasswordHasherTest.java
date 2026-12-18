package com.gymcrm.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class Pbkdf2PasswordHasherTest {

    private final Pbkdf2PasswordHasher hasher = new Pbkdf2PasswordHasher(1_000);

    @Test
    void hashIsVerifiedWithTheSamePassword() {
        String hash = hasher.hash("secret-pass");

        assertTrue(hasher.matches("secret-pass", hash));
        assertFalse(hasher.matches("other-pass", hash));
    }

    @Test
    void hashDoesNotContainThePasswordAndIsSalted() {
        String first = hasher.hash("secret-pass");
        String second = hasher.hash("secret-pass");

        assertFalse(first.contains("secret-pass"));
        assertNotEquals(first, second);
    }

    @Test
    void malformedOrMissingHashNeverMatches() {
        assertFalse(hasher.matches("secret-pass", "plain-text"));
        assertFalse(hasher.matches("secret-pass", "abc$def$ghi"));
        assertFalse(hasher.matches("secret-pass", "100$%%%$%%%"));
        assertFalse(hasher.matches("secret-pass", null));
        assertFalse(hasher.matches(null, hasher.hash("secret-pass")));
    }

    @Test
    void defaultWorkFactorFollowsCurrentGuidance() {
        assertTrue(Pbkdf2PasswordHasher.DEFAULT_ITERATIONS >= 600_000);
        assertTrue(new Pbkdf2PasswordHasher().hash("secret-pass").startsWith("600000$"));
    }

    @Test
    void hashesMadeWithAnotherWorkFactorStillVerify() {
        String old = new Pbkdf2PasswordHasher(500).hash("secret-pass");

        assertTrue(old.startsWith("500$"));
        assertTrue(hasher.matches("secret-pass", old));
    }

    @Test
    void rejectsNonPositiveIterations() {
        assertThrows(IllegalArgumentException.class, () -> new Pbkdf2PasswordHasher(0));
    }

    @Test
    void consumeTimeNeverFailsAndIgnoresNull() {
        assertDoesNotThrow(() -> hasher.consumeTime("anything"));
        assertDoesNotThrow(() -> hasher.consumeTime(null));
    }
}
