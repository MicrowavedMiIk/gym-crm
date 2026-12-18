package com.gymcrm.service;

import com.gymcrm.TestData;
import com.gymcrm.dto.Credentials;
import com.gymcrm.exception.AuthenticationException;
import com.gymcrm.model.Trainee;
import com.gymcrm.model.Trainer;
import com.gymcrm.model.User;
import com.gymcrm.repository.TraineeRepository;
import com.gymcrm.repository.TrainerRepository;
import com.gymcrm.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthenticationServiceTest {

    private static final Credentials NINO = new Credentials("Nino.Beridze", "correct-pass");

    @Mock
    private UserRepository users;
    @Mock
    private TraineeRepository trainees;
    @Mock
    private TrainerRepository trainers;
    @Mock
    private PasswordHasher hasher;
    private AuthenticationService authentication;

    @BeforeEach
    void setUp() {
        authentication = new AuthenticationService(users, trainees, trainers, hasher);
    }

    @Test
    void returnsTheUserWhenPasswordMatches() {
        User user = TestData.user("Nino.Beridze", "Nino", "Beridze");
        when(users.findByUsername("Nino.Beridze")).thenReturn(Optional.of(user));
        when(hasher.matches("correct-pass", "stored-hash")).thenReturn(true);

        assertSame(user, authentication.authenticate(NINO));
    }

    @Test
    void rejectsWrongPassword() {
        when(users.findByUsername("Nino.Beridze"))
                .thenReturn(Optional.of(TestData.user("Nino.Beridze", "Nino", "Beridze")));
        when(hasher.matches("correct-pass", "stored-hash")).thenReturn(false);

        assertThrows(AuthenticationException.class, () -> authentication.authenticate(NINO));
    }

    @Test
    void unknownUserIsRejectedButStillCostsAsMuchTimeAsAWrongPassword() {
        when(users.findByUsername("Nino.Beridze")).thenReturn(Optional.empty());

        assertThrows(AuthenticationException.class, () -> authentication.authenticate(NINO));
        verify(hasher).consumeTime("correct-pass");
        verify(hasher, never()).matches(any(), any());
    }

    @Test
    void deactivatedUserCannotAuthenticate() {
        User user = TestData.user("Nino.Beridze", "Nino", "Beridze");
        user.setActive(false);
        when(users.findByUsername("Nino.Beridze")).thenReturn(Optional.of(user));
        when(hasher.matches("correct-pass", "stored-hash")).thenReturn(true);
        when(trainees.findByUsername("Nino.Beridze")).thenReturn(Optional.of(TestData.trainee(1L, "Nino.Beridze")));
        when(trainers.findByUsername("Nino.Beridze")).thenReturn(Optional.of(TestData.trainer(2L, "Nino.Beridze", "Yoga")));

        assertThrows(AuthenticationException.class, () -> authentication.authenticate(NINO));
        assertThrows(AuthenticationException.class, () -> authentication.authenticateTrainee(NINO));
        assertThrows(AuthenticationException.class, () -> authentication.authenticateTrainer(NINO));
        assertFalse(authentication.traineeCredentialsMatch(NINO));
        assertFalse(authentication.trainerCredentialsMatch(NINO));
    }

    @Test
    void deactivatedUserCanStillBeResolvedForTheActivationSwitch() {
        User user = TestData.user("Nino.Beridze", "Nino", "Beridze");
        user.setActive(false);
        Trainee trainee = TestData.trainee(1L, "Nino.Beridze");
        Trainer trainer = TestData.trainer(2L, "Nino.Beridze", "Yoga");
        when(users.findByUsername("Nino.Beridze")).thenReturn(Optional.of(user));
        when(hasher.matches("correct-pass", "stored-hash")).thenReturn(true);
        when(trainees.findByUsername("Nino.Beridze")).thenReturn(Optional.of(trainee));
        when(trainers.findByUsername("Nino.Beridze")).thenReturn(Optional.of(trainer));

        assertSame(trainee, authentication.authenticateTraineeIgnoringStatus(NINO));
        assertSame(trainer, authentication.authenticateTrainerIgnoringStatus(NINO));
    }

    @Test
    void activationSwitchStillNeedsTheRightPasswordAndRole() {
        when(users.findByUsername("Nino.Beridze"))
                .thenReturn(Optional.of(TestData.user("Nino.Beridze", "Nino", "Beridze")));
        when(hasher.matches("correct-pass", "stored-hash")).thenReturn(false, true);
        when(trainees.findByUsername("Nino.Beridze")).thenReturn(Optional.empty());

        assertThrows(AuthenticationException.class, () -> authentication.authenticateTraineeIgnoringStatus(NINO));
        assertThrows(AuthenticationException.class, () -> authentication.authenticateTraineeIgnoringStatus(NINO));
    }

    @Test
    void rejectsMissingCredentials() {
        assertThrows(IllegalArgumentException.class, () -> authentication.authenticate(null));
        assertThrows(IllegalArgumentException.class,
                () -> authentication.authenticate(new Credentials(" ", "pass")));
        assertThrows(IllegalArgumentException.class,
                () -> authentication.authenticate(new Credentials("Nino.Beridze", null)));
    }

    @Test
    void authenticatesTraineeAndTrainerByRole() {
        User user = TestData.user("Nino.Beridze", "Nino", "Beridze");
        Trainee trainee = TestData.trainee(1L, "Nino.Beridze");
        Trainer trainer = TestData.trainer(2L, "Nino.Beridze", "Yoga");
        when(users.findByUsername("Nino.Beridze")).thenReturn(Optional.of(user));
        when(hasher.matches("correct-pass", "stored-hash")).thenReturn(true);
        when(trainees.findByUsername("Nino.Beridze")).thenReturn(Optional.of(trainee));
        when(trainers.findByUsername("Nino.Beridze")).thenReturn(Optional.of(trainer));

        assertSame(trainee, authentication.authenticateTrainee(NINO));
        assertSame(trainer, authentication.authenticateTrainer(NINO));
    }

    @Test
    void userWithoutTheRoleIsRejected() {
        when(users.findByUsername("Nino.Beridze"))
                .thenReturn(Optional.of(TestData.user("Nino.Beridze", "Nino", "Beridze")));
        when(hasher.matches("correct-pass", "stored-hash")).thenReturn(true);
        when(trainees.findByUsername("Nino.Beridze")).thenReturn(Optional.empty());
        when(trainers.findByUsername("Nino.Beridze")).thenReturn(Optional.empty());

        assertThrows(AuthenticationException.class, () -> authentication.authenticateTrainee(NINO));
        assertThrows(AuthenticationException.class, () -> authentication.authenticateTrainer(NINO));
    }

    @Test
    void credentialsMatchReportsTrueOnlyForTheRightRole() {
        when(users.findByUsername("Nino.Beridze"))
                .thenReturn(Optional.of(TestData.user("Nino.Beridze", "Nino", "Beridze")));
        when(hasher.matches("correct-pass", "stored-hash")).thenReturn(true);
        when(trainees.findByUsername("Nino.Beridze"))
                .thenReturn(Optional.of(TestData.trainee(1L, "Nino.Beridze")));
        when(trainers.findByUsername("Nino.Beridze")).thenReturn(Optional.empty());

        assertTrue(authentication.traineeCredentialsMatch(NINO));
        assertFalse(authentication.trainerCredentialsMatch(NINO));
        assertFalse(authentication.traineeCredentialsMatch(null));
        assertFalse(authentication.trainerCredentialsMatch(new Credentials("", "")));
    }
}
