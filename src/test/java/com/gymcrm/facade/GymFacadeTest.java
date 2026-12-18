package com.gymcrm.facade;

import com.gymcrm.dto.Credentials;
import com.gymcrm.dto.NewTraining;
import com.gymcrm.dto.TraineeProfile;
import com.gymcrm.dto.TraineeTrainingCriteria;
import com.gymcrm.dto.TraineeUpdate;
import com.gymcrm.dto.TrainerProfile;
import com.gymcrm.dto.TrainerSummary;
import com.gymcrm.dto.TrainerTrainingCriteria;
import com.gymcrm.dto.TrainerUpdate;
import com.gymcrm.dto.TrainingInfo;
import com.gymcrm.service.TraineeService;
import com.gymcrm.service.TrainerService;
import com.gymcrm.service.TrainingService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GymFacadeTest {

    private static final Credentials CREDENTIALS = new Credentials("Nino.Beridze", "pass");

    @Mock
    private TraineeService traineeService;
    @Mock
    private TrainerService trainerService;
    @Mock
    private TrainingService trainingService;
    private GymFacade facade;

    @BeforeEach
    void setUp() {
        facade = new GymFacade(traineeService, trainerService, trainingService);
    }

    @Test
    void traineeOperationsGoToTheTraineeService() {
        LocalDate birthday = LocalDate.of(1995, 4, 12);
        TraineeUpdate update = new TraineeUpdate("Nino", "Beridze", birthday, "Batumi");
        TraineeProfile profile = new TraineeProfile("Nino.Beridze", "Nino", "Beridze", birthday, "Batumi", true,
                List.of());
        TraineeTrainingCriteria criteria = TraineeTrainingCriteria.none();
        List<TrainingInfo> trainings = List.of();
        List<TrainerSummary> trainers = List.of();
        when(traineeService.create("Nino", "Beridze", birthday, "Tbilisi")).thenReturn(CREDENTIALS);
        when(traineeService.credentialsMatch(CREDENTIALS)).thenReturn(true);
        when(traineeService.findByUsername(CREDENTIALS, "Nino.Beridze")).thenReturn(profile);
        when(traineeService.update(CREDENTIALS, update)).thenReturn(profile);
        when(traineeService.toggleActive(CREDENTIALS)).thenReturn(false);
        when(traineeService.findTrainings(CREDENTIALS, "Nino.Beridze", criteria)).thenReturn(trainings);
        when(traineeService.findUnassignedTrainers(CREDENTIALS, "Nino.Beridze")).thenReturn(trainers);
        when(traineeService.updateTrainers(CREDENTIALS, "Nino.Beridze", List.of("A.B"))).thenReturn(trainers);

        assertSame(CREDENTIALS, facade.createTrainee("Nino", "Beridze", birthday, "Tbilisi"));
        assertTrue(facade.traineeCredentialsMatch(CREDENTIALS));
        assertSame(profile, facade.getTraineeByUsername(CREDENTIALS, "Nino.Beridze"));
        assertSame(profile, facade.updateTrainee(CREDENTIALS, update));
        assertFalse(facade.switchTraineeActivation(CREDENTIALS));
        assertSame(trainings, facade.getTraineeTrainings(CREDENTIALS, "Nino.Beridze", criteria));
        assertSame(trainers, facade.getUnassignedTrainers(CREDENTIALS, "Nino.Beridze"));
        assertSame(trainers, facade.updateTraineeTrainers(CREDENTIALS, "Nino.Beridze", List.of("A.B")));
        facade.changeTraineePassword(CREDENTIALS, "newPassword1");
        facade.deleteTrainee(CREDENTIALS, "Nino.Beridze");

        verify(traineeService).changePassword(CREDENTIALS, "newPassword1");
        verify(traineeService).delete(CREDENTIALS, "Nino.Beridze");
    }

    @Test
    void trainerOperationsGoToTheTrainerService() {
        TrainerUpdate update = new TrainerUpdate("Levan", "Kapanadze", "Yoga");
        TrainerProfile profile = new TrainerProfile("Levan.Kapanadze", "Levan", "Kapanadze", "Yoga", true, List.of());
        TrainerTrainingCriteria criteria = TrainerTrainingCriteria.none();
        List<TrainingInfo> trainings = List.of();
        when(trainerService.create("Levan", "Kapanadze", "Yoga")).thenReturn(CREDENTIALS);
        when(trainerService.credentialsMatch(CREDENTIALS)).thenReturn(true);
        when(trainerService.findByUsername(CREDENTIALS, "Levan.Kapanadze")).thenReturn(profile);
        when(trainerService.update(CREDENTIALS, update)).thenReturn(profile);
        when(trainerService.toggleActive(CREDENTIALS)).thenReturn(true);
        when(trainerService.findTrainings(CREDENTIALS, "Levan.Kapanadze", criteria)).thenReturn(trainings);

        assertSame(CREDENTIALS, facade.createTrainer("Levan", "Kapanadze", "Yoga"));
        assertTrue(facade.trainerCredentialsMatch(CREDENTIALS));
        assertSame(profile, facade.getTrainerByUsername(CREDENTIALS, "Levan.Kapanadze"));
        assertSame(profile, facade.updateTrainer(CREDENTIALS, update));
        assertTrue(facade.switchTrainerActivation(CREDENTIALS));
        assertSame(trainings, facade.getTrainerTrainings(CREDENTIALS, "Levan.Kapanadze", criteria));
        facade.changeTrainerPassword(CREDENTIALS, "newPassword1");

        verify(trainerService).changePassword(CREDENTIALS, "newPassword1");
    }

    @Test
    void addingATrainingGoesToTheTrainingService() {
        NewTraining request = new NewTraining("Nino.Beridze", "Levan.Kapanadze", "Run", "Fitness",
                LocalDate.of(2026, 3, 1), 30);
        TrainingInfo info = new TrainingInfo("Run", LocalDate.of(2026, 3, 1), "Fitness", 30, "Nino Beridze",
                "Levan Kapanadze");
        when(trainingService.add(CREDENTIALS, request)).thenReturn(info);

        assertEquals(info, facade.addTraining(CREDENTIALS, request));
    }
}
