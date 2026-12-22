package com.gymcrm.service;

import com.gymcrm.TestData;
import com.gymcrm.dto.Credentials;
import com.gymcrm.dto.TrainerProfile;
import com.gymcrm.dto.TrainerTrainingCriteria;
import com.gymcrm.dto.TrainerUpdate;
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
import com.gymcrm.repository.TrainingTypeRepository;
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
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TrainerServiceTest {

    private static final Credentials CREDENTIALS = new Credentials("Levan.Kapanadze", "pass");

    private static final TrainerTrainingCriteria NO_FILTERS = new TrainerTrainingCriteria(null, null, null);

    @Mock
    private TrainerRepository trainers;
    @Mock
    private TraineeRepository trainees;
    @Mock
    private TrainingRepository trainings;
    @Mock
    private TrainingTypeRepository trainingTypes;
    @Mock
    private AuthenticationService authentication;
    @Mock
    private AccountManager accounts;
    @Mock
    private UserRegistrar registrar;
    @Captor
    private ArgumentCaptor<Consumer<User>> persistCaptor;

    private TrainerService service;
    private Trainer trainer;

    @BeforeEach
    void setUp() {
        service = new TrainerService(trainers, trainees, trainings, trainingTypes, authentication, accounts,
                registrar);
        trainer = TestData.trainer(1L, "Levan.Kapanadze", "Fitness");
    }

    @Test
    void createRegistersTrainerWithTheSpecialization() {
        Credentials generated = new Credentials("Levan.Kapanadze", "generated1");
        when(registrar.register(eq("Levan"), eq("Kapanadze"), any())).thenReturn(generated);
        when(trainingTypes.findByName("Fitness")).thenReturn(Optional.of(TestData.trainingType("Fitness")));

        Credentials result = service.create("Levan", "Kapanadze", " Fitness ");

        assertSame(generated, result);
        verify(registrar).register(eq("Levan"), eq("Kapanadze"), persistCaptor.capture());
        User user = TestData.user("Levan.Kapanadze", "Levan", "Kapanadze");
        persistCaptor.getValue().accept(user);
        ArgumentCaptor<Trainer> saved = ArgumentCaptor.forClass(Trainer.class);
        verify(trainers).save(saved.capture());
        assertSame(user, saved.getValue().getUser());
        assertEquals("Fitness", saved.getValue().getSpecialization().getName());
    }

    @Test
    void createFailsForUnknownSpecialization() {
        when(registrar.register(eq("Levan"), eq("Kapanadze"), any()))
                .thenReturn(new Credentials("Levan.Kapanadze", "generated1"));
        when(trainingTypes.findByName("Chess")).thenReturn(Optional.empty());

        service.create("Levan", "Kapanadze", "Chess");

        verify(registrar).register(eq("Levan"), eq("Kapanadze"), persistCaptor.capture());
        Consumer<User> persist = persistCaptor.getValue();
        User user = TestData.user("Levan.Kapanadze", "Levan", "Kapanadze");
        assertThrows(EntityNotFoundException.class, () -> persist.accept(user));
        verifyNoInteractions(trainers);
    }

    @Test
    void createRejectsBlankInputBeforeRegistering() {
        assertThrows(IllegalArgumentException.class, () -> service.create("", "Kapanadze", "Fitness"));
        assertThrows(IllegalArgumentException.class, () -> service.create("Levan", " ", "Fitness"));
        assertThrows(IllegalArgumentException.class, () -> service.create("Levan", "Kapanadze", null));
        verifyNoInteractions(registrar);
    }

    @Test
    void findByUsernameIncludesAssignedTrainees() {
        Trainee trainee = TestData.trainee(5L, "Nino.Beridze");
        when(trainers.findByUsername("Levan.Kapanadze")).thenReturn(Optional.of(trainer));
        when(trainees.findByTrainerId(1L)).thenReturn(List.of(trainee));

        TrainerProfile profile = service.findByUsername(CREDENTIALS, "Levan.Kapanadze");

        assertEquals("Fitness", profile.specialization());
        assertEquals(1, profile.trainees().size());
        assertEquals("Nino.Beridze", profile.trainees().get(0).username());
        verify(authentication).authenticateTrainer(CREDENTIALS);
    }

    @Test
    void findByUsernameFailsForUnknownTrainer() {
        when(trainers.findByUsername("Nobody")).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class, () -> service.findByUsername(CREDENTIALS, "Nobody"));
        assertThrows(IllegalArgumentException.class, () -> service.findByUsername(CREDENTIALS, null));
    }

    @Test
    void findTrainingsMapsResultsAndUsesEmptyCriteriaByDefault() {
        Trainee trainee = TestData.trainee(5L, "Nino.Beridze");
        Training training = new Training(trainee, trainer, "Morning run", TestData.trainingType("Fitness"),
                LocalDate.of(2026, 3, 1), 45);
        when(authentication.authenticateTrainer(CREDENTIALS)).thenReturn(trainer);
        when(trainings.findForTrainer(eq("Levan.Kapanadze"), eq(NO_FILTERS)))
                .thenReturn(List.of(training));

        List<TrainingInfo> result = service.findTrainings(CREDENTIALS, "Levan.Kapanadze",
                NO_FILTERS);

        assertEquals(1, result.size());
        assertEquals("Nino Beridze", result.get(0).traineeName());
    }

    @Test
    void findTrainingsRejectsBackwardsRangeAndForeignUsername() {
        when(authentication.authenticateTrainer(CREDENTIALS)).thenReturn(trainer);
        TrainerTrainingCriteria backwards =
                new TrainerTrainingCriteria(LocalDate.of(2026, 5, 1), LocalDate.of(2026, 4, 1), null);

        assertThrows(IllegalArgumentException.class,
                () -> service.findTrainings(CREDENTIALS, "Levan.Kapanadze", backwards));
        assertThrows(AccessDeniedException.class,
                () -> service.findTrainings(CREDENTIALS, "Other.Person", NO_FILTERS));
        verifyNoInteractions(trainings);
    }

    @Test
    void updateChangesNamesAndActiveFlagButNotSpecialization() {
        when(authentication.authenticateTrainer(CREDENTIALS)).thenReturn(trainer);
        when(trainees.findByTrainerId(1L)).thenReturn(List.of());

        TrainerProfile profile = service.update(CREDENTIALS, "Levan.Kapanadze",
                new TrainerUpdate("Levan.Kapanadze", " Mari ", "Gelashvili", false));

        assertEquals("Mari", trainer.getUser().getFirstName());
        assertEquals("Gelashvili", trainer.getUser().getLastName());
        assertEquals("Fitness", profile.specialization());
        verify(accounts).setActive(trainer.getUser(), false);
    }

    @Test
    void invalidOrForeignUpdateChangesNothing() {
        when(authentication.authenticateTrainer(CREDENTIALS)).thenReturn(trainer);
        TrainerUpdate blank = new TrainerUpdate("Levan.Kapanadze", " ", "Gelashvili", true);
        TrainerUpdate foreign = new TrainerUpdate("Other.Person", "Mari", "Gelashvili", true);

        assertThrows(IllegalArgumentException.class, () -> service.update(CREDENTIALS, "Levan.Kapanadze", blank));
        assertThrows(IllegalArgumentException.class, () -> service.update(CREDENTIALS, "Levan.Kapanadze", null));
        assertThrows(AccessDeniedException.class, () -> service.update(CREDENTIALS, "Levan.Kapanadze", foreign));
        assertThrows(AccessDeniedException.class, () -> service.update(CREDENTIALS, "Other.Person", blank));
        assertEquals("Levan", trainer.getUser().getFirstName());
        verifyNoInteractions(accounts);
    }
}
