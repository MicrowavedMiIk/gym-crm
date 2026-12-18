package com.gymcrm.service;

import com.gymcrm.dao.Dao;
import com.gymcrm.exception.EntityNotFoundException;
import com.gymcrm.model.User;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;

public abstract class AbstractUserService<T extends User> {

    private static final Logger log = LoggerFactory.getLogger(AbstractUserService.class);
    private static final Object REGISTRATION_LOCK = new Object();

    private UsernameGenerator usernameGenerator;
    private PasswordGenerator passwordGenerator;

    @Autowired
    public void setUsernameGenerator(UsernameGenerator usernameGenerator) {
        this.usernameGenerator = usernameGenerator;
    }

    @Autowired
    public void setPasswordGenerator(PasswordGenerator passwordGenerator) {
        this.passwordGenerator = passwordGenerator;
    }

    protected T register(T user, Dao<T> dao) {
        user.setActive(true);
        user.setPassword(passwordGenerator.generate());
        synchronized (REGISTRATION_LOCK) {
            user.setUsername(usernameGenerator.generate(user.getFirstName(), user.getLastName()));
            dao.save(user);
        }
        log.debug("Registered {} with id={}", user.getClass().getSimpleName(), user.getUserId());
        return user;
    }

    protected T saveChanges(T profile, Dao<T> dao, String label) {
        Validation.requireNonNull(profile, label);
        Long id = Validation.requireNonNull(profile.getUserId(), label + " id");
        profile.setFirstName(Validation.requireText(profile.getFirstName(), "First name"));
        profile.setLastName(Validation.requireText(profile.getLastName(), "Last name"));
        T existing = requireExisting(id, dao, label);
        profile.setUsername(existing.getUsername());
        profile.setPassword(existing.getPassword());
        return dao.save(profile);
    }

    protected T requireExisting(Long id, Dao<T> dao, String label) {
        return dao.findById(id).orElseThrow(() -> {
            log.warn("{} with id={} not found", label, id);
            return new EntityNotFoundException(label, id);
        });
    }
}
