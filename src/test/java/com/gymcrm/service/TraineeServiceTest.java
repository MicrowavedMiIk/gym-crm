package com.gymcrm.service;

import com.gymcrm.TestData;
import com.gymcrm.dto.Credentials;
import com.gymcrm.dto.TraineeProfile;
import com.gymcrm.dto.TraineeTrainingCriteria;
import com.gymcrm.dto.TraineeUpdate;
import com.gymcrm.dto.TrainerSummary;
import com.gymcrm.dto.TrainingInfo;
import com.gymcrm.exception.AccessDeniedException;
import com.gymcrm.exception.EntityNotFoundException;
import com.gymcrm.model.Trainee;
import com.gymcrm.model.Trainer;
import com.gymcrm.model.Training;
import com.gymcrm.model.User;
import com.gymcrm.repository.TraineeRepository;
import com.gymcrm.repository.TrainerRepository;
import com.gymcrm.repository.TrainingRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TraineeServiceTest {

    private static final Credentials CREDENTIALS = new Credentials("Nino.Beridze", "pass");

    private static final TraineeTrainingCriteria NO_FILTERS = new TraineeTrainingCriteria(null, null, null, null);

    @Mock
    private TraineeRepository trainees;
    @Mock
    private TrainerRepository trainers;
    @Mock
    private TrainingRepository trainings;
    @Mock
    private AuthenticationService authentication;
    @Mock
    private AccountManager accounts;
    @Mock
    private UserRegistrar registrar;
    @Captor
    private ArgumentCaptor<Consumer<User>> persistCaptor;

    private TraineeService service;
    private Trainee trainee;

    @BeforeEach
    void setUp() {
        service = new TraineeService(trainees, trainers, trainings, authentication, accounts, registrar);
        trainee = TestData.trainee(1L, "Nino.Beridze");
    }

    @Test
    void createRegistersTraineeWithTheGivenDetails() {
        Credentials generated = new Credentials("Nino.Beridze", "generated1");
        when(registrar.register(eq("Nino"), eq("Beridze"), any())).thenReturn(generated);

        Credentials result = service.create(" Nino ", "Beridze", LocalDate.of(1995, 4, 12), "Tbilisi");

        assertSame(generated, result);
        verify(registrar).register(eq("Nino"), eq("Beridze"), persistCaptor.capture());
        User user = TestData.user("Nino.Beridze", "Nino", "Beridze");
        persistCaptor.getValue().accept(user);
        ArgumentCaptor<Trainee> saved = ArgumentCaptor.forClass(Trainee.class);
        verify(trainees).save(saved.capture());
        assertSame(user, saved.getValue().getUser());
        assertEquals(LocalDate.of(1995, 4, 12), saved.getValue().getDateOfBirth());
        assertEquals("Tbilisi", saved.getValue().getAddress());
    }

    @Test
    void createRejectsInvalidInputBeforeRegistering() {
        assertThrows(IllegalArgumentException.class, () -> service.create(" ", "Beridze", null, null));
        assertThrows(IllegalArgumentException.class, () -> service.create("Nino", null, null, null));
        assertThrows(IllegalArgumentException.class,
                () -> service.create("Nino", "Beridze", LocalDate.now().plusDays(1), null));
        verifyNoInteractions(registrar);
    }

    @Test
    void findByUsernameReturnsProfileWithTrainers() {
        Trainer trainer = TestData.trainer(2L, "Levan.Kapanadze", "Fitness");
        trainee.replaceTrainers(List.of(trainer));
        trainee.setAddress("Tbilisi");
        when(authentication.authenticateTrainee(CREDENTIALS)).thenReturn(trainee);
        when(trainees.findWithTrainersByUsername("Nino.Beridze")).thenReturn(Optional.of(trainee));

        TraineeProfile profile = service.findByUsername(CREDENTIALS, "Nino.Beridze");

        assertEquals("Nino.Beridze", profile.username());
        assertEquals("Tbilisi", profile.address());
        assertTrue(profile.active());
        assertEquals(1, profile.trainers().size());
        assertEquals("Fitness", profile.trainers().get(0).specialization());
    }

    @Test
    void updateChangesProfileFields() {
        when(authentication.authenticateTrainee(CREDENTIALS)).thenReturn(trainee);

        TraineeProfile profile = service.update(CREDENTIALS, "Nino.Beridze",
                new TraineeUpdate("Nino.Beridze", " Ana ", "Lomidze", LocalDate.of(2000, 1, 2), "Batumi", true));

        assertEquals("Ana", trainee.getUser().getFirstName());
        assertEquals("Lomidze", trainee.getUser().getLastName());
        assertEquals(LocalDate.of(2000, 1, 2), trainee.getDateOfBirth());
        assertEquals("Batumi", profile.address());
        assertEquals("Nino.Beridze", trainee.getUser().getUsername());
    }

    @Test
    void updateWithInvalidDataChangesNothing() {
        when(authentication.authenticateTrainee(CREDENTIALS)).thenReturn(trainee);

        assertThrows(IllegalArgumentException.class,
                () -> service.update(CREDENTIALS, "Nino.Beridze",
                new TraineeUpdate("Nino.Beridze", " ", "Lomidze", null, "Batumi", true)));
        assertThrows(IllegalArgumentException.class, () -> service.update(CREDENTIALS, "Nino.Beridze",
                new TraineeUpdate("Nino.Beridze", "Ana", "Lomidze", LocalDate.now().plusDays(1), "Batumi", true)));
        assertThrows(IllegalArgumentException.class, () -> service.update(CREDENTIALS, "Nino.Beridze", null));
        assertEquals("Nino", trainee.getUser().getFirstName());
    }

    @Test
    void deleteRemovesOwnProfile() {
        when(authentication.authenticateTrainee(CREDENTIALS)).thenReturn(trainee);

        service.delete(CREDENTIALS, "Nino.Beridze");

        verify(trainees).delete(trainee);
    }

    @Test
    void deleteOfSomeoneElseIsDenied() {
        when(authentication.authenticateTrainee(CREDENTIALS)).thenReturn(trainee);

        assertThrows(AccessDeniedException.class, () -> service.delete(CREDENTIALS, "Other.Person"));
        assertThrows(AccessDeniedException.class, () -> service.delete(CREDENTIALS, null));
        verify(trainees, never()).delete(any());
    }

    @Test
    void findTrainingsMapsResultsAndUsesEmptyCriteriaByDefault() {
        Trainer trainer = TestData.trainer(2L, "Levan.Kapanadze", "Fitness");
        Training training = new Training(trainee, trainer, "Morning run", TestData.trainingType("Fitness"),
                LocalDate.of(2026, 3, 1), 45);
        when(authentication.authenticateTrainee(CREDENTIALS)).thenReturn(trainee);
        when(trainings.findForTrainee(eq("Nino.Beridze"), eq(NO_FILTERS)))
                .thenReturn(List.of(training));

        List<TrainingInfo> result = service.findTrainings(CREDENTIALS, "Nino.Beridze",
                NO_FILTERS);

        assertEquals(1, result.size());
        assertEquals("Morning run", result.get(0).name());
        assertEquals("Fitness", result.get(0).trainingType());
        assertEquals(45, result.get(0).durationMinutes());
        assertEquals("Levan Kapanadze", result.get(0).trainerName());
    }

    @Test
    void findTrainingsRejectsBackwardsRangeAndForeignUsername() {
        when(authentication.authenticateTrainee(CREDENTIALS)).thenReturn(trainee);
        TraineeTrainingCriteria backwards =
                new TraineeTrainingCriteria(LocalDate.of(2026, 5, 1), LocalDate.of(2026, 4, 1), null, null);

        assertThrows(IllegalArgumentException.class,
                () -> service.findTrainings(CREDENTIALS, "Nino.Beridze", backwards));
        assertThrows(AccessDeniedException.class,
                () -> service.findTrainings(CREDENTIALS, "Other.Person", NO_FILTERS));
        verifyNoInteractions(trainings);
    }

    @Test
    void findUnassignedTrainersMapsTheRepositoryResult() {
        when(authentication.authenticateTrainee(CREDENTIALS)).thenReturn(trainee);
        when(trainers.findNotAssignedTo(1L))
                .thenReturn(List.of(TestData.trainer(2L, "Levan.Kapanadze", "Fitness")));

        List<TrainerSummary> result = service.findUnassignedTrainers(CREDENTIALS, "Nino.Beridze");

        assertEquals(1, result.size());
        assertEquals("Levan.Kapanadze", result.get(0).username());
        assertThrows(AccessDeniedException.class,
                () -> service.findUnassignedTrainers(CREDENTIALS, "Other.Person"));
    }

    @Test
    void updateTrainersReplacesTheWholeList() {
        Trainer old = TestData.trainer(3L, "Old.Trainer", "Yoga");
        Trainer first = TestData.trainer(1L, "First.Trainer", "Fitness");
        Trainer second = TestData.trainer(2L, "Second.Trainer", "Zumba");
        trainee.replaceTrainers(List.of(old));
        when(authentication.authenticateTrainee(CREDENTIALS)).thenReturn(trainee);
        when(trainers.findByUsernames(eq(Set.of("First.Trainer", "Second.Trainer"))))
                .thenReturn(List.of(first, second));

        List<TrainerSummary> result =
                service.updateTrainers(CREDENTIALS, "Nino.Beridze", List.of("First.Trainer", "Second.Trainer"));

        assertEquals(2, result.size());
        assertEquals(Set.of(first, second), trainee.getTrainers());
    }

    @Test
    void updateTrainersWithAnUnknownTrainerChangesNothing() {
        Trainer old = TestData.trainer(3L, "Old.Trainer", "Yoga");
        trainee.replaceTrainers(List.of(old));
        when(authentication.authenticateTrainee(CREDENTIALS)).thenReturn(trainee);
        when(trainers.findByUsernames(eq(Set.of("Old.Trainer", "Ghost.Trainer")))).thenReturn(List.of(old));

        assertThrows(EntityNotFoundException.class,
                () -> service.updateTrainers(CREDENTIALS, "Nino.Beridze", List.of("Old.Trainer", "Ghost.Trainer")));
        assertEquals(Set.of(old), trainee.getTrainers());
    }

    @Test
    void updateTrainersWithAnEmptyListClearsAssignments() {
        trainee.replaceTrainers(List.of(TestData.trainer(3L, "Old.Trainer", "Yoga")));
        when(authentication.authenticateTrainee(CREDENTIALS)).thenReturn(trainee);

        List<TrainerSummary> result = service.updateTrainers(CREDENTIALS, "Nino.Beridze", List.of());

        assertTrue(result.isEmpty());
        assertTrue(trainee.getTrainers().isEmpty());
        verifyNoInteractions(trainers);
    }

    @Test
    void updateTrainersRejectsNullAndBlankNames() {
        when(authentication.authenticateTrainee(CREDENTIALS)).thenReturn(trainee);

        assertThrows(IllegalArgumentException.class,
                () -> service.updateTrainers(CREDENTIALS, "Nino.Beridze", null));
        assertThrows(IllegalArgumentException.class,
                () -> service.updateTrainers(CREDENTIALS, "Nino.Beridze", List.of(" ")));
    }

    @Test
    void findByUsernameOfAnotherTraineeIsDenied() {
        when(authentication.authenticateTrainee(CREDENTIALS)).thenReturn(trainee);

        assertThrows(AccessDeniedException.class, () -> service.findByUsername(CREDENTIALS, "Other.Person"));
        verifyNoInteractions(trainees);
    }

    @Test
    void updateAppliesTheActiveFlag() {
        when(authentication.authenticateTrainee(CREDENTIALS)).thenReturn(trainee);

        service.update(CREDENTIALS, "Nino.Beridze",
                new TraineeUpdate("Nino.Beridze", "Nino", "Beridze", null, "Batumi", false));

        verify(accounts).setActive(trainee.getUser(), false);
    }

    @Test
    void updateForAnotherUsernameIsDenied() {
        when(authentication.authenticateTrainee(CREDENTIALS)).thenReturn(trainee);
        TraineeUpdate own = new TraineeUpdate("Nino.Beridze", "Ana", "Lomidze", null, null, true);
        TraineeUpdate foreign = new TraineeUpdate("Other.Person", "Ana", "Lomidze", null, null, true);

        assertThrows(AccessDeniedException.class, () -> service.update(CREDENTIALS, "Other.Person", own));
        assertThrows(AccessDeniedException.class, () -> service.update(CREDENTIALS, "Nino.Beridze", foreign));
        assertEquals("Nino", trainee.getUser().getFirstName());
    }
}
