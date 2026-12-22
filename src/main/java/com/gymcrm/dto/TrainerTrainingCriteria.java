package com.gymcrm.dto;

import java.time.LocalDate;

public record TrainerTrainingCriteria(LocalDate from, LocalDate to, String traineeName) {
}
