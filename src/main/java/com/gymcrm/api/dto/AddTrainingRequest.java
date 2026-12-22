package com.gymcrm.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record AddTrainingRequest(
        @Schema(example = "Nino.Beridze") @NotBlank String traineeUsername,
        @Schema(example = "Levan.Kapanadze") @NotBlank String trainerUsername,
        @Schema(example = "Morning run") @NotBlank @Size(max = FieldLimits.MAX_TEXT_LENGTH) String trainingName,
        @Schema(example = "2026-02-01") @NotNull LocalDate trainingDate,
        @Schema(description = "Duration in minutes", example = "45") @NotNull @Positive Integer trainingDuration) {
}
