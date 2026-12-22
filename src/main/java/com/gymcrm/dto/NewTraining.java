package com.gymcrm.dto;

import java.time.LocalDate;

public record NewTraining(
        String traineeUsername,
        String trainerUsername,
        String name,
        LocalDate date,
        int durationMinutes) {
}
