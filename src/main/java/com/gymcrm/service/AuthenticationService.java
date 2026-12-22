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
        User user = verifyPassword(credentials);
        Trainee trainee = traineeOf(user);
        requireActive(user);
        return trainee;
    }

    public Trainer authenticateTrainer(Credentials credentials) {
        User user = verifyPassword(credentials);
        Trainer trainer = trainerOf(user);
        requireActive(user);
        return trainer;
    }

    public User authenticateIgnoringStatus(Credentials credentials, Role role) {
        User user = verifyPassword(credentials);
        switch (role) {
            case TRAINEE -> traineeOf(user);
            case TRAINER -> trainerOf(user);
        }
        return user;
    }

    private User verifyPassword(Credentials credentials) {
        Validation.requireNonNull(credentials, "Credentials");
        String username = Validation.requireText(credentials.username(), "Username");
        Validation.requireText(credentials.password(), "Password");
        Optional<User> found = users.findByUsername(username);
        if (found.isEmpty()) {
            hasher.consumeTime(credentials.password());
            throw failed(username);
        }
        User user = found.get();
        if (!hasher.matches(credentials.password(), user.getPassword())) {
            throw failed(username);
        }
        return user;
    }

    private Trainee traineeOf(User user) {
        return trainees.findByUsername(user.getUsername()).orElseThrow(() -> {
            log.warn("User '{}' is not a trainee", user.getUsername());
            return new AuthenticationException(FAILURE_MESSAGE);
        });
    }

    private Trainer trainerOf(User user) {
        return trainers.findByUsername(user.getUsername()).orElseThrow(() -> {
            log.warn("User '{}' is not a trainer", user.getUsername());
            return new AuthenticationException(FAILURE_MESSAGE);
        });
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
