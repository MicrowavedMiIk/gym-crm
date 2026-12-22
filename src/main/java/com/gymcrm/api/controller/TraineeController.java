package com.gymcrm.api.controller;

import com.gymcrm.api.docs.BadRequestResponse;
import com.gymcrm.api.docs.ConflictResponse;
import com.gymcrm.api.docs.ForbiddenResponse;
import com.gymcrm.api.docs.NotFoundResponse;
import com.gymcrm.api.docs.UnauthorizedResponse;
import com.gymcrm.api.dto.ActivationRequest;
import com.gymcrm.api.dto.RegistrationResponse;
import com.gymcrm.api.dto.TraineeProfileResponse;
import com.gymcrm.api.dto.TraineeRegistrationRequest;
import com.gymcrm.api.dto.TraineeTrainersRequest;
import com.gymcrm.api.dto.TraineeTrainingResponse;
import com.gymcrm.api.dto.TraineeUpdateRequest;
import com.gymcrm.api.dto.TrainerReference;
import com.gymcrm.api.dto.TrainerResponse;
import com.gymcrm.api.dto.TrainersListResponse;
import com.gymcrm.api.mapper.ApiMapper;
import com.gymcrm.config.OpenApiConfig;
import com.gymcrm.dto.Credentials;
import com.gymcrm.dto.TraineeTrainingCriteria;
import com.gymcrm.dto.TraineeUpdate;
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
import org.springframework.web.bind.annotation.DeleteMapping;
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
@RequestMapping("/api/v1/trainees")
@Tag(name = "Trainees", description = "Registration and management of trainee profiles")
@SecurityRequirement(name = OpenApiConfig.BASIC_AUTH)
public class TraineeController {

    private final GymFacade gym;

    public TraineeController(GymFacade gym) {
        this.gym = gym;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @SecurityRequirements
    @Operation(summary = "Register a trainee",
            description = "Creates a trainee profile and generates the username and password. "
                    + "Not idempotent: every call creates a new profile, and a repeated name gets a numbered username. "
                    + "The password is only returned here.")
    @ApiResponse(responseCode = "201", description = "The trainee was created")
    @BadRequestResponse
    public RegistrationResponse register(@Valid @RequestBody TraineeRegistrationRequest request) {
        Credentials created = gym.createTrainee(request.firstName(), request.lastName(), request.dateOfBirth(),
                request.address());
        return new RegistrationResponse(created.username(), created.password());
    }

    @GetMapping("/{username}")
    @Operation(summary = "Get a trainee profile",
            description = "Returns your own profile only. Safe and idempotent.")
    @ApiResponse(responseCode = "200", description = "The trainee profile with the assigned trainers")
    @UnauthorizedResponse
    @ForbiddenResponse
    public TraineeProfileResponse getProfile(@Parameter(hidden = true) Credentials credentials,
                                             @Parameter(description = "Username of the profile")
            @PathVariable("username") String username) {
        return ApiMapper.toResponse(gym.getTraineeByUsername(credentials, username));
    }

    @PutMapping("/{username}")
    @Operation(summary = "Update a trainee profile",
            description = "Replaces the editable fields of your own profile. The username cannot be changed. "
                    + "Idempotent: the same body always leads to the same state.")
    @ApiResponse(responseCode = "200", description = "The updated trainee profile")
    @BadRequestResponse
    @UnauthorizedResponse
    @ForbiddenResponse
    public TraineeProfileResponse updateProfile(@Parameter(hidden = true) Credentials credentials,
                                                @Parameter(description = "Username of the profile")
            @PathVariable("username") String username,
                                                @Valid @RequestBody TraineeUpdateRequest request) {
        TraineeUpdate update = new TraineeUpdate(request.username(), request.firstName(), request.lastName(), request.dateOfBirth(),
                request.address(), request.isActive());
        return ApiMapper.toResponse(gym.updateTrainee(credentials, username, update));
    }

    @DeleteMapping("/{username}")
    @Operation(summary = "Delete a trainee profile",
            description = "Permanently deletes your own profile together with all of its trainings. "
                    + "After a successful deletion the account "
                    + "no longer exists and its credentials cannot be used again.")
    @ApiResponse(responseCode = "200", description = "The trainee and the trainings were deleted")
    @UnauthorizedResponse
    @ForbiddenResponse
    public void delete(@Parameter(hidden = true) Credentials credentials, @Parameter(description = "Username of the profile")
            @PathVariable("username") String username) {
        gym.deleteTrainee(credentials, username);
    }

    @GetMapping("/{username}/unassigned-trainers")
    @Operation(summary = "List active trainers not yet assigned to the trainee",
            description = "Safe and idempotent.")
    @ApiResponse(responseCode = "200", description = "Active trainers that are not assigned to this trainee")
    @UnauthorizedResponse
    @ForbiddenResponse
    public List<TrainerResponse> getUnassignedTrainers(@Parameter(hidden = true) Credentials credentials,
                                                       @Parameter(description = "Username of the profile")
            @PathVariable("username") String username) {
        return ApiMapper.toTrainerResponses(gym.getUnassignedTrainers(credentials, username));
    }

    @PutMapping("/{username}/trainers")
    @Operation(summary = "Replace the trainers of a trainee",
            description = "Sets the complete list of assigned trainers. Idempotent. "
                    + "If one username does not exist nothing is changed.")
    @ApiResponse(responseCode = "200", description = "The new list of trainers")
    @BadRequestResponse
    @UnauthorizedResponse
    @ForbiddenResponse
    @NotFoundResponse
    public TrainersListResponse updateTrainers(@Parameter(hidden = true) Credentials credentials,
                                               @Parameter(description = "Username of the profile")
            @PathVariable("username") String username,
                                               @Valid @RequestBody TraineeTrainersRequest request) {
        List<String> usernames = request.trainers().stream().map(TrainerReference::username).toList();
        return new TrainersListResponse(
                ApiMapper.toTrainerResponses(gym.updateTraineeTrainers(credentials, username, usernames)));
    }

    @GetMapping("/{username}/trainings")
    @Operation(summary = "List the trainings of a trainee",
            description = "All filters are optional and can be combined. The trainer name can be a first name, "
                    + "a last name or a full name. Safe and idempotent.")
    @ApiResponse(responseCode = "200", description = "The matching trainings")
    @BadRequestResponse
    @UnauthorizedResponse
    @ForbiddenResponse
    public List<TraineeTrainingResponse> getTrainings(
            @Parameter(hidden = true) Credentials credentials,
            @Parameter(description = "Username of the profile")
            @PathVariable("username") String username,
            @Parameter(description = "Earliest training date, inclusive", example = "2026-01-01")
            @RequestParam(value = "periodFrom", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate periodFrom,
            @Parameter(description = "Latest training date, inclusive", example = "2026-12-31")
            @RequestParam(value = "periodTo", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate periodTo,
            @Parameter(description = "Trainer name", example = "Levan Kapanadze")
            @RequestParam(value = "trainerName", required = false)
            String trainerName,
            @Parameter(description = "Training type name", example = "Fitness")
            @RequestParam(value = "trainingType", required = false)
            String trainingType) {
        TraineeTrainingCriteria criteria = new TraineeTrainingCriteria(periodFrom, periodTo, trainerName,
                trainingType);
        return gym.getTraineeTrainings(credentials, username, criteria).stream()
                .map(ApiMapper::toTraineeTraining)
                .toList();
    }

    @PatchMapping("/{username}/activation")
    @Operation(summary = "Activate or deactivate a trainee",
            description = "Not idempotent: asking for the state the account is already in fails with 409. "
                    + "A deactivated trainee can still call this to switch the account back on.")
    @ApiResponse(responseCode = "200", description = "The new state was set")
    @BadRequestResponse
    @UnauthorizedResponse
    @ForbiddenResponse
    @ConflictResponse
    public void changeActivation(@Parameter(hidden = true) Credentials credentials,
                                 @Parameter(description = "Username of the profile")
            @PathVariable("username") String username,
                                 @Valid @RequestBody ActivationRequest request) {
        gym.setTraineeActive(credentials, username, request.isActive());
    }
}
