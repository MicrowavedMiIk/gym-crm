package com.gymcrm.dto;

import java.time.LocalDate;

public record TraineeTrainingCriteria(LocalDate from, LocalDate to, String trainerName, String trainingType) {

    public static TraineeTrainingCriteria none() {
        return new TraineeTrainingCriteria(null, null, null, null);
    }
}
