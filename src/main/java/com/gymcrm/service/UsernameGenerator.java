package com.gymcrm.service;

import com.gymcrm.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class UsernameGenerator {

    private static final Logger log = LoggerFactory.getLogger(UsernameGenerator.class);

    private final UserRepository users;

    public UsernameGenerator(UserRepository users) {
        this.users = users;
    }

    public String generate(String firstName, String lastName) {
        String base = firstName.trim() + "." + lastName.trim();
        String candidate = base;
        int serial = 0;
        while (users.existsByUsernameIgnoreCase(candidate)) {
            serial++;
            candidate = base + serial;
        }
        log.debug("Username '{}' generated, serial={}", candidate, serial);
        return candidate;
    }
}
