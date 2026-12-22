package com.gymcrm.api.dto;

import com.gymcrm.service.AccountManager;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record PasswordChangeRequest(
        @Schema(example = "Nino.Beridze") @NotBlank String username,
        @NotBlank String oldPassword,
        @Schema(description = "At least " + AccountManager.MIN_PASSWORD_LENGTH + " characters")
        @NotBlank
        @Size(min = AccountManager.MIN_PASSWORD_LENGTH, message = "must have at least {min} characters")
        String newPassword) {
}
