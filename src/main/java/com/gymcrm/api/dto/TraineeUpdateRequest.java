package com.gymcrm.api.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record TraineeUpdateRequest(
        @Schema(example = "Nino.Beridze") @NotBlank String username,
        @Schema(example = "Nino") @NotBlank @Size(max = FieldLimits.MAX_TEXT_LENGTH) String firstName,
        @Schema(example = "Beridze") @NotBlank @Size(max = FieldLimits.MAX_TEXT_LENGTH) String lastName,
        @Schema(example = "1995-04-12", nullable = true) @PastOrPresent LocalDate dateOfBirth,
        @Schema(example = "5 Chavchavadze St, Tbilisi", nullable = true) @Size(max = FieldLimits.MAX_TEXT_LENGTH) String address,
        @JsonProperty("isActive") @NotNull Boolean isActive) {
}
