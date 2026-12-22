package com.gymcrm.api.controller;

import com.gymcrm.api.docs.BadRequestResponse;
import com.gymcrm.api.docs.UnauthorizedResponse;
import com.gymcrm.api.dto.PasswordChangeRequest;
import com.gymcrm.dto.Credentials;
import com.gymcrm.facade.GymFacade;
import com.gymcrm.config.OpenApiConfig;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Authentication", description = "Login check and password change for trainees and trainers")
public class AuthController {

    private final GymFacade gym;

    public AuthController(GymFacade gym) {
        this.gym = gym;
    }

    @GetMapping("/login")
    @SecurityRequirement(name = OpenApiConfig.BASIC_AUTH)
    @Operation(summary = "Log in",
            description = "Checks the username and password sent in the Basic Authorization header. "
                    + "Safe and idempotent: it changes nothing. Deactivated accounts are rejected.")
    @ApiResponse(responseCode = "200", description = "The credentials are valid")
    @UnauthorizedResponse
    public void login(@Parameter(hidden = true) Credentials credentials) {
        gym.login(credentials);
    }

    @PutMapping("/password")
    @SecurityRequirements
    @Operation(summary = "Change password",
            description = "Replaces the password of a trainee or trainer. The old password in the body is the "
                    + "authentication. Not safely repeatable: after a successful change the old "
                    + "password is no longer valid, so the same request returns 401.")
    @ApiResponse(responseCode = "200", description = "The password was changed")
    @BadRequestResponse
    @UnauthorizedResponse
    public void changePassword(@Valid @RequestBody PasswordChangeRequest request) {
        gym.changePassword(new Credentials(request.username(), request.oldPassword()), request.newPassword());
    }
}
