package com.gymcrm.model;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ModelTest {

    @Test
    void userToStringNeverLeaksPassword() {
        Trainee trainee = new Trainee();
        trainee.setUserId(1L);
        trainee.setUsername("Tamar.Gelashvili");
        trainee.setPassword("topSecret99");

        assertFalse(trainee.toString().contains("topSecret99"));
        assertTrue(trainee.toString().contains("Tamar.Gelashvili"));
    }

    @Test
    void trainingTypeIgnoresCaseAndSurroundingSpaces() {
        assertEquals(new TrainingType("Yoga"), new TrainingType(" yoga "));
        assertEquals(new TrainingType("Yoga").hashCode(), new TrainingType("YOGA").hashCode());
        assertNotEquals(new TrainingType("Yoga"), new TrainingType("Box"));
        assertEquals("Yoga", new TrainingType("Yoga").toString());
        assertThrows(IllegalArgumentException.class, () -> new TrainingType(" "));
    }

    @Test
    void trainingTypeHashCodeDoesNotDependOnDefaultLocale() {
        Locale original = Locale.getDefault();
        try {
            Locale.setDefault(Locale.forLanguageTag("tr-TR"));
            assertEquals(new TrainingType("TITLE"), new TrainingType("title"));
            assertEquals(new TrainingType("TITLE").hashCode(), new TrainingType("title").hashCode());
        } finally {
            Locale.setDefault(original);
        }
    }

    @Test
    void trainingFieldsAndToString() {
        Training training = new Training();
        training.setId(3L);
        training.setTrainingName("Flow");
        training.setTrainingType(new TrainingType("Yoga"));

        assertEquals(3L, training.getId());
        assertTrue(training.toString().contains("Flow"));
    }

    @Test
    void trainerAndTraineeFields() {
        Trainer trainer = new Trainer();
        trainer.setFirstName("A");
        trainer.setLastName("B");
        trainer.setActive(false);
        assertEquals("A", trainer.getFirstName());
        assertEquals("B", trainer.getLastName());
        assertFalse(trainer.isActive());

        Trainee trainee = new Trainee();
        trainee.setId(4L);
        assertEquals(4L, trainee.getUserId());
    }

    @Test
    void traineeCopyHasSameValuesButIsAnotherObject() {
        Trainee trainee = new Trainee();
        trainee.setUserId(1L);
        trainee.setFirstName("Nino");
        trainee.setLastName("Beridze");
        trainee.setUsername("Nino.Beridze");
        trainee.setPassword("pw");
        trainee.setActive(false);
        trainee.setDateOfBirth(LocalDate.of(2000, 1, 2));
        trainee.setAddress("Tbilisi");

        Trainee copy = trainee.copy();

        assertNotSame(trainee, copy);
        assertEquals(1L, copy.getUserId());
        assertEquals("Nino", copy.getFirstName());
        assertEquals("Beridze", copy.getLastName());
        assertEquals("Nino.Beridze", copy.getUsername());
        assertEquals("pw", copy.getPassword());
        assertFalse(copy.isActive());
        assertEquals(LocalDate.of(2000, 1, 2), copy.getDateOfBirth());
        assertEquals("Tbilisi", copy.getAddress());
    }

    @Test
    void trainerCopyKeepsSpecialization() {
        Trainer trainer = new Trainer();
        trainer.setUserId(2L);
        trainer.setSpecialization(new TrainingType("Yoga"));

        Trainer copy = trainer.copy();

        assertNotSame(trainer, copy);
        assertEquals(2L, copy.getUserId());
        assertEquals(new TrainingType("Yoga"), copy.getSpecialization());
    }

    @Test
    void trainingCopyKeepsAllFields() {
        Training training = new Training();
        training.setId(5L);
        training.setTraineeId(1L);
        training.setTrainerId(2L);
        training.setTrainingName("Flow");
        training.setTrainingType(new TrainingType("Yoga"));
        training.setTrainingDate(LocalDate.of(2026, 3, 4));
        training.setDurationMinutes(45);

        Training copy = training.copy();

        assertNotSame(training, copy);
        assertEquals(5L, copy.getId());
        assertEquals(1L, copy.getTraineeId());
        assertEquals(2L, copy.getTrainerId());
        assertEquals("Flow", copy.getTrainingName());
        assertEquals(new TrainingType("Yoga"), copy.getTrainingType());
        assertEquals(LocalDate.of(2026, 3, 4), copy.getTrainingDate());
        assertEquals(45, copy.getDurationMinutes());
    }
}
