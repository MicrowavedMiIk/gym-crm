package com.gymcrm.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

public record TrainerReference(@Schema(example = "Levan.Kapanadze") @NotBlank String username) {
}
