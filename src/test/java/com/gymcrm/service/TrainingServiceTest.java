package com.gymcrm.service;

import com.gymcrm.dao.TraineeDao;
import com.gymcrm.dao.TrainerDao;
import com.gymcrm.dao.TrainingDao;
import com.gymcrm.exception.EntityNotFoundException;
import com.gymcrm.model.Trainee;
import com.gymcrm.model.Trainer;
import com.gymcrm.model.Training;
import com.gymcrm.model.TrainingType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TrainingServiceTest {

    private final TrainingType yoga = new TrainingType("Yoga");
    private final LocalDate date = LocalDate.of(2026, 2, 1);

    @Mock
    private TrainingDao trainingDao;
    @Mock
    private TraineeDao traineeDao;
    @Mock
    private TrainerDao trainerDao;
    private TrainingService service;

    @BeforeEach
    void setUp() {
        service = new TrainingService();
        service.setTrainingDao(trainingDao);
        service.setTraineeDao(traineeDao);
        service.setTrainerDao(trainerDao);
    }

    @Test
    void createSavesTrainingWhenParticipantsExist() {
        when(traineeDao.findById(1L)).thenReturn(Optional.of(new Trainee()));
        when(trainerDao.findById(2L)).thenReturn(Optional.of(new Trainer()));
        when(trainingDao.save(any(Training.class))).thenAnswer(i -> i.getArgument(0));

        Training created = service.create(1L, 2L, " Flow ", yoga, date, 45);

        assertEquals("Flow", created.getTrainingName());
        assertEquals(1L, created.getTraineeId());
        assertEquals(2L, created.getTrainerId());
        assertEquals(45, created.getDurationMinutes());
        assertEquals(date, created.getTrainingDate());
        assertEquals(yoga, created.getTrainingType());
    }

    @Test
    void createFailsForUnknownTrainee() {
        when(traineeDao.findById(1L)).thenReturn(Optional.empty());
        assertThrows(EntityNotFoundException.class, () -> service.create(1L, 2L, "Flow", yoga, date, 45));
    }

    @Test
    void createFailsForUnknownTrainer() {
        when(traineeDao.findById(1L)).thenReturn(Optional.of(new Trainee()));
        when(trainerDao.findById(2L)).thenReturn(Optional.empty());
        assertThrows(EntityNotFoundException.class, () -> service.create(1L, 2L, "Flow", yoga, date, 45));
    }

    @Test
    void createValidatesInput() {
        assertThrows(IllegalArgumentException.class, () -> service.create(1L, 2L, "", yoga, date, 45));
        assertThrows(IllegalArgumentException.class, () -> service.create(1L, 2L, "Flow", yoga, date, 0));
        assertThrows(IllegalArgumentException.class, () -> service.create(1L, 2L, "Flow", null, date, 10));
        assertThrows(IllegalArgumentException.class, () -> service.create(1L, 2L, "Flow", yoga, null, 10));
        assertThrows(IllegalArgumentException.class, () -> service.create(null, 2L, "Flow", yoga, date, 10));
        assertThrows(IllegalArgumentException.class, () -> service.create(1L, null, "Flow", yoga, date, 10));
    }

    @Test
    void selectDelegates() {
        Training training = new Training();
        when(trainingDao.findById(1L)).thenReturn(Optional.of(training));
        when(trainingDao.findAll()).thenReturn(List.of(training));

        assertTrue(service.findById(1L).isPresent());
        assertEquals(1, service.findAll().size());
    }
}
