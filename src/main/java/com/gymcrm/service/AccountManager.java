package com.gymcrm.service;

import com.gymcrm.exception.StateConflictException;
import com.gymcrm.model.User;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class AccountManager {

    public static final int MIN_PASSWORD_LENGTH = 8;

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

    public void setActive(User user, boolean active) {
        if (user.isActive() == active) {
            return;
        }
        user.setActive(active);
        log.info("User '{}' is now {}", user.getUsername(), state(active));
    }

    public void changeActive(User user, boolean active) {
        if (user.isActive() == active) {
            log.warn("User '{}' is already {}", user.getUsername(), state(active));
            throw new StateConflictException("User '" + user.getUsername() + "' is already " + state(active));
        }
        setActive(user, active);
    }

    private static String state(boolean active) {
        return active ? "active" : "inactive";
    }
}
