package com.gymcrm.service;

import com.gymcrm.model.User;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class AccountManager {

    static final int MIN_PASSWORD_LENGTH = 8;

    private static final Logger log = LoggerFactory.getLogger(AccountManager.class);

    private final PasswordHasher hasher;

    public AccountManager(PasswordHasher hasher) {
        this.hasher = hasher;
    }

    public void changePassword(User user, String newPassword) {
        Validation.requireText(newPassword, "New password");
        if (newPassword.length() < MIN_PASSWORD_LENGTH) {
            log.warn("Validation failed: new password for '{}' is too short", user.getUsername());
            throw new IllegalArgumentException(
                    "New password must have at least " + MIN_PASSWORD_LENGTH + " characters");
        }
        user.setPassword(hasher.hash(newPassword));
        log.info("Password changed for '{}'", user.getUsername());
    }

    public boolean toggleActive(User user) {
        user.setActive(!user.isActive());
        log.info("User '{}' is now {}", user.getUsername(), user.isActive() ? "active" : "inactive");
        return user.isActive();
    }
}
