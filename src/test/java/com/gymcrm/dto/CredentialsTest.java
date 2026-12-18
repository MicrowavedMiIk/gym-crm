package com.gymcrm.dto;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CredentialsTest {

    @Test
    void toStringNeverContainsThePassword() {
        Credentials credentials = new Credentials("Nino.Beridze", "superSecret1");

        assertTrue(credentials.toString().contains("Nino.Beridze"));
        assertFalse(credentials.toString().contains("superSecret1"));
    }

    @Test
    void emptyCriteriaHaveNoFilters() {
        TraineeTrainingCriteria forTrainee = TraineeTrainingCriteria.none();
        TrainerTrainingCriteria forTrainer = TrainerTrainingCriteria.none();

        assertNull(forTrainee.from());
        assertNull(forTrainee.to());
        assertNull(forTrainee.trainerName());
        assertNull(forTrainee.trainingType());
        assertNull(forTrainer.from());
        assertNull(forTrainer.to());
        assertNull(forTrainer.traineeName());
    }
}
