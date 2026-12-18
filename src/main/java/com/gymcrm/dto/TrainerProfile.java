package com.gymcrm.dto;

import java.util.List;

public record TrainerProfile(
        String username,
        String firstName,
        String lastName,
        String specialization,
        boolean active,
        List<TraineeSummary> trainees) {
}
