package com.gymcrm.service;

import com.gymcrm.dao.UsernameLookup;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class UsernameGenerator {

    private final List<UsernameLookup> lookups;

    public String generate(String firstName, String lastName) {
        String base = firstName.trim() + "." + lastName.trim();
        String candidate = base;
        int serial = 0;
        while (isTaken(candidate)) {
            serial++;
            candidate = base + serial;
        }
        log.debug("Username '{}' generated, serial={}", candidate, serial);
        return candidate;
    }

    private boolean isTaken(String username) {
        return lookups.stream().anyMatch(lookup -> lookup.existsByUsername(username));
    }
}
