package com.gymcrm.dto;

import java.time.LocalDate;

public record TrainerTrainingCriteria(LocalDate from, LocalDate to, String traineeName) {

    public static TrainerTrainingCriteria none() {
        return new TrainerTrainingCriteria(null, null, null);
    }
}
