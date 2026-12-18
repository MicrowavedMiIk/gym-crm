package com.gymcrm.service;

import com.gymcrm.dto.Credentials;
import com.gymcrm.model.User;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.function.Consumer;

@Component
public class UserRegistrar {

    private static final Logger log = LoggerFactory.getLogger(UserRegistrar.class);
    private static final Object REGISTRATION_LOCK = new Object();

    private final UsernameGenerator usernameGenerator;
    private final PasswordGenerator passwordGenerator;
    private final PasswordHasher hasher;
    private final TransactionTemplate transaction;

    public UserRegistrar(UsernameGenerator usernameGenerator, PasswordGenerator passwordGenerator,
                         PasswordHasher hasher, PlatformTransactionManager transactionManager) {
        this.usernameGenerator = usernameGenerator;
        this.passwordGenerator = passwordGenerator;
        this.hasher = hasher;
        this.transaction = new TransactionTemplate(transactionManager);
    }

    public Credentials register(String firstName, String lastName, Consumer<User> persist) {
        String rawPassword = passwordGenerator.generate();
        String passwordHash = hasher.hash(rawPassword);
        String username;
        synchronized (REGISTRATION_LOCK) {
            username = transaction.execute(status -> {
                User user = new User();
                user.setFirstName(firstName);
                user.setLastName(lastName);
                user.setUsername(usernameGenerator.generate(firstName, lastName));
                user.setPassword(passwordHash);
                user.setActive(true);
                persist.accept(user);
                return user.getUsername();
            });
        }
        log.info("Registered new user '{}'", username);
        return new Credentials(username, rawPassword);
    }
}
