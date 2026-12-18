package com.gymcrm.service;

import com.gymcrm.TestData;
import com.gymcrm.model.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AccountManagerTest {

    private final PasswordHasher hasher = new Pbkdf2PasswordHasher();
    private AccountManager accounts;
    private User user;

    @BeforeEach
    void setUp() {
        accounts = new AccountManager(hasher);
        user = TestData.user("Nino.Beridze", "Nino", "Beridze");
    }

    @Test
    void changePasswordStoresOnlyTheHash() {
        accounts.changePassword(user, "brandNew123");

        assertNotEquals("brandNew123", user.getPassword());
        assertTrue(hasher.matches("brandNew123", user.getPassword()));
    }

    @Test
    void changePasswordRejectsBlankAndShortValues() {
        assertThrows(IllegalArgumentException.class, () -> accounts.changePassword(user, " "));
        assertThrows(IllegalArgumentException.class, () -> accounts.changePassword(user, null));
        assertThrows(IllegalArgumentException.class, () -> accounts.changePassword(user, "short"));
        assertEquals("stored-hash", user.getPassword());
    }

    @Test
    void toggleActiveFlipsTheFlagEveryTime() {
        assertFalse(accounts.toggleActive(user));
        assertFalse(user.isActive());
        assertTrue(accounts.toggleActive(user));
        assertTrue(user.isActive());
    }
}
