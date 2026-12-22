package com.gymcrm.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record TrainerRegistrationRequest(
        @Schema(example = "Levan") @NotBlank @Size(max = FieldLimits.MAX_TEXT_LENGTH) String firstName,
        @Schema(example = "Kapanadze") @NotBlank @Size(max = FieldLimits.MAX_TEXT_LENGTH) String lastName,
        @Schema(description = "Name of an existing training type", example = "Fitness") @NotBlank String specialization) {
}
