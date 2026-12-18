package com.gymcrm.dto;

import java.time.LocalDate;
import java.util.List;

public record TraineeProfile(
        String username,
        String firstName,
        String lastName,
        LocalDate dateOfBirth,
        String address,
        boolean active,
        List<TrainerSummary> trainers) {
}
