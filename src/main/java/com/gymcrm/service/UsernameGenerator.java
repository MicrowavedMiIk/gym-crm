package com.gymcrm.service;

import com.gymcrm.dao.UsernameLookup;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class UsernameGenerator {

    private static final Logger log = LoggerFactory.getLogger(UsernameGenerator.class);

    private List<UsernameLookup> lookups = List.of();

    @Autowired
    public void setLookups(List<UsernameLookup> lookups) {
        this.lookups = lookups;
    }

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
