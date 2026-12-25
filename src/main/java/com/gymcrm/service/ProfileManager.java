package com.gymcrm.service;

import com.gymcrm.dao.ProfileDao;
import com.gymcrm.exception.EntityNotFoundException;
import com.gymcrm.model.User;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.Assert;

/** Profile rules shared by trainees and trainers, used by their services through composition. */
@Slf4j
@Component
@RequiredArgsConstructor
public class ProfileManager {

    private final UsernameGenerator usernameGenerator;
    private final PasswordGenerator passwordGenerator;
    private final Object registrationLock = new Object();

    public <T extends User> T register(T user, ProfileDao<T> dao) {
        Assert.hasText(user.getFirstName(), "First name must not be blank");
        Assert.hasText(user.getLastName(), "Last name must not be blank");
        user.setFirstName(user.getFirstName().trim());
        user.setLastName(user.getLastName().trim());
        user.setActive(true);
        user.setPassword(passwordGenerator.generate());
        synchronized (registrationLock) {
            user.setUsername(usernameGenerator.generate(user.getFirstName(), user.getLastName()));
            dao.save(user);
        }
        log.debug("Registered {} with id={}", user.getClass().getSimpleName(), user.getUserId());
        return user;
    }

    /** Saves the whole profile, but username and password always come from the stored record. */
    public <T extends User> T update(T profile, ProfileDao<T> dao, String label) {
        Assert.notNull(profile, label + " must not be null");
        Assert.notNull(profile.getUserId(), label + " id must not be null");
        Assert.hasText(profile.getFirstName(), "First name must not be blank");
        Assert.hasText(profile.getLastName(), "Last name must not be blank");
        T existing = getExisting(profile.getUserId(), dao, label);
        profile.setFirstName(profile.getFirstName().trim());
        profile.setLastName(profile.getLastName().trim());
        profile.setUsername(existing.getUsername());
        profile.setPassword(existing.getPassword());
        return dao.save(profile);
    }

    public <T extends User> T getExisting(Long id, ProfileDao<T> dao, String label) {
        return dao.findById(id).orElseThrow(() -> {
            log.warn("{} with id={} not found", label, id);
            return new EntityNotFoundException(label, id);
        });
    }
}
