package com.gymcrm.dto;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CredentialsTest {

    @Test
    void toStringNeverContainsThePassword() {
        Credentials credentials = new Credentials("Nino.Beridze", "superSecret1");

        assertTrue(credentials.toString().contains("Nino.Beridze"));
        assertFalse(credentials.toString().contains("superSecret1"));
    }
}
