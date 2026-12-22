package com.gymcrm.api.controller;

import com.gymcrm.api.docs.BadRequestResponse;
import com.gymcrm.api.docs.ConflictResponse;
import com.gymcrm.api.docs.ForbiddenResponse;
import com.gymcrm.api.docs.NotFoundResponse;
import com.gymcrm.api.docs.UnauthorizedResponse;
import com.gymcrm.api.dto.ActivationRequest;
import com.gymcrm.api.dto.RegistrationResponse;
import com.gymcrm.api.dto.TrainerProfileResponse;
import com.gymcrm.api.dto.TrainerRegistrationRequest;
import com.gymcrm.api.dto.TrainerTrainingResponse;
import com.gymcrm.api.dto.TrainerUpdateRequest;
import com.gymcrm.api.mapper.ApiMapper;
import com.gymcrm.config.OpenApiConfig;
import com.gymcrm.dto.Credentials;
import com.gymcrm.dto.TrainerTrainingCriteria;
import com.gymcrm.dto.TrainerUpdate;
import com.gymcrm.facade.GymFacade;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1/trainers")
@Tag(name = "Trainers", description = "Registration and management of trainer profiles")
@SecurityRequirement(name = OpenApiConfig.BASIC_AUTH)
public class TrainerController {

    private final GymFacade gym;

    public TrainerController(GymFacade gym) {
        this.gym = gym;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @SecurityRequirements
    @Operation(summary = "Register a trainer",
            description = "Creates a trainer profile and generates the username and password. "
                    + "Not idempotent: every call creates a new profile. The password is only returned here.")
    @ApiResponse(responseCode = "201", description = "The trainer was created")
    @BadRequestResponse
    @NotFoundResponse
    public RegistrationResponse register(@Valid @RequestBody TrainerRegistrationRequest request) {
        Credentials created = gym.createTrainer(request.firstName(), request.lastName(), request.specialization());
        return new RegistrationResponse(created.username(), created.password());
    }

    @GetMapping("/{username}")
    @Operation(summary = "Get a trainer profile",
            description = "Needs trainer credentials. Safe and idempotent.")
    @ApiResponse(responseCode = "200", description = "The trainer profile with the assigned trainees")
    @UnauthorizedResponse
    @NotFoundResponse
    public TrainerProfileResponse getProfile(@Parameter(hidden = true) Credentials credentials,
                                             @Parameter(description = "Username of the profile")
            @PathVariable("username") String username) {
        return ApiMapper.toResponse(gym.getTrainerByUsername(credentials, username));
    }

    @PutMapping("/{username}")
    @Operation(summary = "Update a trainer profile",
            description = "Replaces the editable fields of your own profile. The username and the specialization "
                    + "cannot be changed. Idempotent: the same body always leads to the same state.")
    @ApiResponse(responseCode = "200", description = "The updated trainer profile")
    @BadRequestResponse
    @UnauthorizedResponse
    @ForbiddenResponse
    public TrainerProfileResponse updateProfile(@Parameter(hidden = true) Credentials credentials,
                                                @Parameter(description = "Username of the profile")
            @PathVariable("username") String username,
                                                @Valid @RequestBody TrainerUpdateRequest request) {
        TrainerUpdate update = new TrainerUpdate(request.username(), request.firstName(),
                request.lastName(), request.isActive());
        return ApiMapper.toResponse(gym.updateTrainer(credentials, username, update));
    }

    @GetMapping("/{username}/trainings")
    @Operation(summary = "List the trainings of a trainer",
            description = "All filters are optional and can be combined. The trainee name can be a first name, "
                    + "a last name or a full name. Safe and idempotent.")
    @ApiResponse(responseCode = "200", description = "The matching trainings")
    @BadRequestResponse
    @UnauthorizedResponse
    @ForbiddenResponse
    public List<TrainerTrainingResponse> getTrainings(
            @Parameter(hidden = true) Credentials credentials,
            @Parameter(description = "Username of the profile")
            @PathVariable("username") String username,
            @Parameter(description = "Earliest training date, inclusive", example = "2026-01-01")
            @RequestParam(value = "periodFrom", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate periodFrom,
            @Parameter(description = "Latest training date, inclusive", example = "2026-12-31")
            @RequestParam(value = "periodTo", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate periodTo,
            @Parameter(description = "Trainee name", example = "Nino Beridze")
            @RequestParam(value = "traineeName", required = false)
            String traineeName) {
        TrainerTrainingCriteria criteria = new TrainerTrainingCriteria(periodFrom, periodTo, traineeName);
        return gym.getTrainerTrainings(credentials, username, criteria).stream()
                .map(ApiMapper::toTrainerTraining)
                .toList();
    }

    @PatchMapping("/{username}/activation")
    @Operation(summary = "Activate or deactivate a trainer",
            description = "Not idempotent: asking for the state the account is already in fails with 409. "
                    + "A deactivated trainer can still call this to switch the account back on.")
    @ApiResponse(responseCode = "200", description = "The new state was set")
    @BadRequestResponse
    @UnauthorizedResponse
    @ForbiddenResponse
    @ConflictResponse
    public void changeActivation(@Parameter(hidden = true) Credentials credentials,
                                 @Parameter(description = "Username of the profile")
            @PathVariable("username") String username,
                                 @Valid @RequestBody ActivationRequest request) {
        gym.setTrainerActive(credentials, username, request.isActive());
    }
}
