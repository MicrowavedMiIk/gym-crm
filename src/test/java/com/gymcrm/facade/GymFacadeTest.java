package com.gymcrm.facade;

import com.gymcrm.model.Trainee;
import com.gymcrm.model.Trainer;
import com.gymcrm.model.TrainingType;
import com.gymcrm.service.TraineeService;
import com.gymcrm.service.TrainerService;
import com.gymcrm.service.TrainingService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GymFacadeTest {

    @Mock
    private TraineeService traineeService;
    @Mock
    private TrainerService trainerService;
    @Mock
    private TrainingService trainingService;

    @Test
    void delegatesToServices() {
        GymFacade facade = new GymFacade(traineeService, trainerService, trainingService);
        Trainee trainee = new Trainee();
        Trainer trainer = new Trainer();
        LocalDate date = LocalDate.of(2026, 1, 1);
        TrainingType type = new TrainingType("Yoga");

        when(traineeService.create("A", "B", date, "x")).thenReturn(trainee);
        when(traineeService.update(trainee)).thenReturn(trainee);
        when(traineeService.findById(1L)).thenReturn(Optional.of(trainee));
        when(traineeService.findAll()).thenReturn(List.of(trainee));
        when(trainerService.create("C", "D", type)).thenReturn(trainer);
        when(trainerService.update(trainer)).thenReturn(trainer);
        when(trainerService.findById(2L)).thenReturn(Optional.of(trainer));
        when(trainerService.findAll()).thenReturn(List.of(trainer));
        when(trainingService.findById(3L)).thenReturn(Optional.empty());
        when(trainingService.findAll()).thenReturn(List.of());

        assertSame(trainee, facade.createTrainee("A", "B", date, "x"));
        assertSame(trainee, facade.updateTrainee(trainee));
        facade.deleteTrainee(1L);
        verify(traineeService).delete(1L);
        assertEquals(1, facade.listTrainees().size());
        assertSame(trainee, facade.getTrainee(1L).orElseThrow());

        assertSame(trainer, facade.createTrainer("C", "D", type));
        assertSame(trainer, facade.updateTrainer(trainer));
        assertSame(trainer, facade.getTrainer(2L).orElseThrow());
        assertEquals(1, facade.listTrainers().size());

        facade.createTraining(1L, 2L, "n", type, date, 30);
        verify(trainingService).create(1L, 2L, "n", type, date, 30);
        assertEquals(Optional.empty(), facade.getTraining(3L));
        assertEquals(0, facade.listTrainings().size());
    }
}
