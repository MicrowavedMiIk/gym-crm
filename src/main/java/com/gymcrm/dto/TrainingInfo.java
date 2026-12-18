package com.gymcrm.dto;

import java.time.LocalDate;

public record TrainingInfo(
        String name,
        LocalDate date,
        String trainingType,
        int durationMinutes,
        String traineeName,
        String trainerName) {
}
