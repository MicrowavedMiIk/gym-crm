package com.gymcrm.model;

import org.junit.jupiter.api.Test;

import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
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
}
