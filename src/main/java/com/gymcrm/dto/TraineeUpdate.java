package com.gymcrm.dto;

import java.time.LocalDate;

public record TraineeUpdate(
        String username,
        String firstName,
        String lastName,
        LocalDate dateOfBirth,
        String address,
        boolean active) {
}
