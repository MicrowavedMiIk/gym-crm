package com.gymcrm.service;

import com.gymcrm.exception.AccessDeniedException;
import com.gymcrm.model.User;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

final class AccessRules {

    private static final Logger log = LoggerFactory.getLogger(AccessRules.class);

    private AccessRules() {
    }

    static void requireSelf(User user, String username) {
        if (!user.getUsername().equals(username)) {
            log.warn("User '{}' tried to access the data of '{}'", user.getUsername(), username);
            throw new AccessDeniedException("Users can only access their own data");
        }
    }
}
