package com.gymcrm.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record TraineeRegistrationRequest(
        @Schema(example = "Nino") @NotBlank @Size(max = FieldLimits.MAX_TEXT_LENGTH) String firstName,
        @Schema(example = "Beridze") @NotBlank @Size(max = FieldLimits.MAX_TEXT_LENGTH) String lastName,
        @Schema(example = "1995-04-12", nullable = true) @PastOrPresent LocalDate dateOfBirth,
        @Schema(example = "12 Rustaveli Ave, Tbilisi", nullable = true) @Size(max = FieldLimits.MAX_TEXT_LENGTH) String address) {
}
