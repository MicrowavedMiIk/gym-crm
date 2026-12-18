package com.gymcrm.service;

import com.gymcrm.dto.Credentials;
import com.gymcrm.exception.AuthenticationException;
import com.gymcrm.model.Trainee;
import com.gymcrm.model.Trainer;
import com.gymcrm.model.User;
import com.gymcrm.repository.TraineeRepository;
import com.gymcrm.repository.TrainerRepository;
import com.gymcrm.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * Checks username and password. Deactivated accounts cannot authenticate, with one exception: the
 * {@code ...IgnoringStatus} methods exist only so a deactivated user can switch the account back on.
 */
@Service
@Transactional(readOnly = true)
public class AuthenticationService {

    private static final Logger log = LoggerFactory.getLogger(AuthenticationService.class);
    private static final String FAILURE_MESSAGE = "Invalid username or password";
    private static final String DEACTIVATED_MESSAGE = "Account is deactivated";

    private final UserRepository users;
    private final TraineeRepository trainees;
    private final TrainerRepository trainers;
    private final PasswordHasher hasher;

    public AuthenticationService(UserRepository users, TraineeRepository trainees, TrainerRepository trainers,
                                 PasswordHasher hasher) {
        this.users = users;
        this.trainees = trainees;
        this.trainers = trainers;
        this.hasher = hasher;
    }

    public User authenticate(Credentials credentials) {
        User user = verifyPassword(credentials);
        requireActive(user);
        log.debug("Authenticated user '{}'", user.getUsername());
        return user;
    }

    public Trainee authenticateTrainee(Credentials credentials) {
        return traineeOf(verifyPassword(credentials), true);
    }

    public Trainer authenticateTrainer(Credentials credentials) {
        return trainerOf(verifyPassword(credentials), true);
    }

    /** Only for switching a trainee's activation, which must work for a deactivated account too. */
    public Trainee authenticateTraineeIgnoringStatus(Credentials credentials) {
        return traineeOf(verifyPassword(credentials), false);
    }

    /** Only for switching a trainer's activation, which must work for a deactivated account too. */
    public Trainer authenticateTrainerIgnoringStatus(Credentials credentials) {
        return trainerOf(verifyPassword(credentials), false);
    }

    public boolean traineeCredentialsMatch(Credentials credentials) {
        try {
            authenticateTrainee(credentials);
            return true;
        } catch (AuthenticationException | IllegalArgumentException e) {
            return false;
        }
    }

    public boolean trainerCredentialsMatch(Credentials credentials) {
        try {
            authenticateTrainer(credentials);
            return true;
        } catch (AuthenticationException | IllegalArgumentException e) {
            return false;
        }
    }

    private User verifyPassword(Credentials credentials) {
        Validation.requireNonNull(credentials, "Credentials");
        String username = Validation.requireText(credentials.username(), "Username");
        Validation.requireText(credentials.password(), "Password");
        Optional<User> found = users.findByUsername(username);
        if (found.isEmpty()) {
            hasher.consumeTime(credentials.password()); // same cost as a real check: no username enumeration
            throw failed(username);
        }
        User user = found.get();
        if (!hasher.matches(credentials.password(), user.getPassword())) {
            throw failed(username);
        }
        return user;
    }

    private Trainee traineeOf(User user, boolean mustBeActive) {
        Trainee trainee = trainees.findByUsername(user.getUsername()).orElseThrow(() -> {
            log.warn("User '{}' is not a trainee", user.getUsername());
            return new AuthenticationException(FAILURE_MESSAGE);
        });
        if (mustBeActive) {
            requireActive(user);
        }
        return trainee;
    }

    private Trainer trainerOf(User user, boolean mustBeActive) {
        Trainer trainer = trainers.findByUsername(user.getUsername()).orElseThrow(() -> {
            log.warn("User '{}' is not a trainer", user.getUsername());
            return new AuthenticationException(FAILURE_MESSAGE);
        });
        if (mustBeActive) {
            requireActive(user);
        }
        return trainer;
    }

    private void requireActive(User user) {
        if (!user.isActive()) {
            log.warn("Deactivated user '{}' tried to authenticate", user.getUsername());
            throw new AuthenticationException(DEACTIVATED_MESSAGE);
        }
    }

    private AuthenticationException failed(String username) {
        log.warn("Authentication failed for username '{}'", username);
        return new AuthenticationException(FAILURE_MESSAGE);
    }
}
