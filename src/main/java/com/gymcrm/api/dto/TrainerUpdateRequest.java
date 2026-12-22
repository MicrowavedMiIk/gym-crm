package com.gymcrm.api.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record TrainerUpdateRequest(
        @Schema(example = "Levan.Kapanadze") @NotBlank String username,
        @Schema(example = "Levan") @NotBlank @Size(max = FieldLimits.MAX_TEXT_LENGTH) String firstName,
        @Schema(example = "Kapanadze") @NotBlank @Size(max = FieldLimits.MAX_TEXT_LENGTH) String lastName,
        @Schema(description = "Read only: any value sent here is ignored", accessMode = Schema.AccessMode.READ_ONLY, nullable = true) String specialization,
        @JsonProperty("isActive") @NotNull Boolean isActive) {
}
