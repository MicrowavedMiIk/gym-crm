package com.gymcrm.service;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RandomPasswordGeneratorTest {

    private final RandomPasswordGenerator generator = new RandomPasswordGenerator();

    @Test
    void generatesTenAlphanumericCharacters() {
        for (int i = 0; i < 100; i++) {
            String password = generator.generate();
            assertEquals(10, password.length());
            assertTrue(password.matches("[A-Za-z0-9]{10}"));
        }
    }

    @Test
    void generatesDifferentPasswords() {
        Set<String> unique = new HashSet<>();
        for (int i = 0; i < 50; i++) {
            unique.add(generator.generate());
        }
        assertTrue(unique.size() > 45);
    }
}
