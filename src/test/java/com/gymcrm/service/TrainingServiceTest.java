package com.gymcrm.service;

import com.gymcrm.TestData;
import com.gymcrm.dto.Credentials;
import com.gymcrm.dto.NewTraining;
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
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TrainingServiceTest {

    private static final Credentials NINO = new Credentials("Nino.Beridze", "pass");
    private static final LocalDate DATE = LocalDate.of(2026, 3, 1);

    @Mock
    private TrainingRepository trainings;
    @Mock
    private TraineeRepository trainees;
    @Mock
    private TrainerRepository trainers;
    @Mock
    private TrainingTypeRepository trainingTypes;
    @Mock
    private AuthenticationService authentication;

    private TrainingService service;
    private Trainee trainee;
    private Trainer trainer;

    @BeforeEach
    void setUp() {
        service = new TrainingService(trainings, trainees, trainers, trainingTypes, authentication);
        trainee = TestData.trainee(1L, "Nino.Beridze");
        trainer = TestData.trainer(2L, "Levan.Kapanadze", "Fitness");
    }

    private NewTraining request(String traineeUsername, String trainerUsername, String name, String type,
                                LocalDate date, int minutes) {
        return new NewTraining(traineeUsername, trainerUsername, name, type, date, minutes);
    }

    private void callerIs(User user) {
        when(authentication.authenticate(NINO)).thenReturn(user);
    }

    @Test
    void addSavesTrainingForTheTraineeAndTrainer() {
        callerIs(trainee.getUser());
        when(trainees.findByUsername("Nino.Beridze")).thenReturn(Optional.of(trainee));
        when(trainers.findByUsername("Levan.Kapanadze")).thenReturn(Optional.of(trainer));
        when(trainingTypes.findByName("Fitness")).thenReturn(Optional.of(TestData.trainingType("Fitness")));
        when(trainings.save(any(Training.class))).thenAnswer(invocation -> invocation.getArgument(0));

        TrainingInfo info = service.add(NINO,
                request("Nino.Beridze", "Levan.Kapanadze", " Morning run ", "Fitness", DATE, 45));

        ArgumentCaptor<Training> saved = ArgumentCaptor.forClass(Training.class);
        verify(trainings).save(saved.capture());
        assertSame(trainee, saved.getValue().getTrainee());
        assertSame(trainer, saved.getValue().getTrainer());
        assertEquals("Morning run", saved.getValue().getTrainingName());
        assertEquals(DATE, saved.getValue().getTrainingDate());
        assertEquals(45, saved.getValue().getDuration());
        assertEquals("Morning run", info.name());
        assertEquals("Nino Beridze", info.traineeName());
        assertEquals("Levan Kapanadze", info.trainerName());
    }

    @Test
    void trainerOfTheTrainingCanAddItToo() {
        callerIs(trainer.getUser());
        when(trainees.findByUsername("Nino.Beridze")).thenReturn(Optional.of(trainee));
        when(trainers.findByUsername("Levan.Kapanadze")).thenReturn(Optional.of(trainer));
        when(trainingTypes.findByName("Fitness")).thenReturn(Optional.of(TestData.trainingType("Fitness")));
        when(trainings.save(any(Training.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.add(NINO, request("Nino.Beridze", "Levan.Kapanadze", "Run", "Fitness", DATE, 30));

        verify(trainings).save(any(Training.class));
    }

    @Test
    void addRejectsInvalidInput() {
        callerIs(trainee.getUser());

        assertThrows(IllegalArgumentException.class, () -> service.add(NINO, null));
        assertThrows(IllegalArgumentException.class,
                () -> service.add(NINO, request(" ", "Levan.Kapanadze", "Run", "Fitness", DATE, 30)));
        assertThrows(IllegalArgumentException.class,
                () -> service.add(NINO, request("Nino.Beridze", null, "Run", "Fitness", DATE, 30)));
        assertThrows(IllegalArgumentException.class,
                () -> service.add(NINO, request("Nino.Beridze", "Levan.Kapanadze", "", "Fitness", DATE, 30)));
        assertThrows(IllegalArgumentException.class,
                () -> service.add(NINO, request("Nino.Beridze", "Levan.Kapanadze", "Run", " ", DATE, 30)));
        assertThrows(IllegalArgumentException.class,
                () -> service.add(NINO, request("Nino.Beridze", "Levan.Kapanadze", "Run", "Fitness", null, 30)));
        assertThrows(IllegalArgumentException.class,
                () -> service.add(NINO, request("Nino.Beridze", "Levan.Kapanadze", "Run", "Fitness", DATE, 0)));
        verify(trainings, never()).save(any());
    }

    @Test
    void outsiderCannotAddTraining() {
        callerIs(TestData.user("Someone.Else", "Someone", "Else"));

        assertThrows(AccessDeniedException.class, () -> service.add(NINO,
                request("Nino.Beridze", "Levan.Kapanadze", "Run", "Fitness", DATE, 30)));
        verify(trainings, never()).save(any());
    }

    @Test
    void addFailsForUnknownTraineeTrainerOrType() {
        callerIs(trainee.getUser());
        when(trainees.findByUsername("Nino.Beridze")).thenReturn(Optional.of(trainee));
        when(trainers.findByUsername("Levan.Kapanadze")).thenReturn(Optional.of(trainer));
        when(trainers.findByUsername("Ghost.Trainer")).thenReturn(Optional.empty());
        when(trainingTypes.findByName("Chess")).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class, () -> service.add(NINO,
                request("Nino.Beridze", "Ghost.Trainer", "Run", "Fitness", DATE, 30)));
        assertThrows(EntityNotFoundException.class, () -> service.add(NINO,
                request("Nino.Beridze", "Levan.Kapanadze", "Run", "Chess", DATE, 30)));
        verify(trainings, never()).save(any());
    }
}
