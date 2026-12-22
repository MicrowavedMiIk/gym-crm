package com.gymcrm.api.controller;

import com.gymcrm.api.docs.BadRequestResponse;
import com.gymcrm.api.docs.ForbiddenResponse;
import com.gymcrm.api.docs.NotFoundResponse;
import com.gymcrm.api.docs.UnauthorizedResponse;
import com.gymcrm.api.dto.AddTrainingRequest;
import com.gymcrm.config.OpenApiConfig;
import com.gymcrm.dto.Credentials;
import com.gymcrm.dto.NewTraining;
import com.gymcrm.facade.GymFacade;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/trainings")
@Tag(name = "Trainings", description = "Adding trainings")
@SecurityRequirement(name = OpenApiConfig.BASIC_AUTH)
public class TrainingController {

    private final GymFacade gym;

    public TrainingController(GymFacade gym) {
        this.gym = gym;
    }

    @PostMapping
    @Operation(summary = "Add a training",
            description = "Needs the credentials of the trainee or of the trainer of the training. The training "
                    + "type is the specialization of the trainer. Trainings cannot be changed or deleted "
                    + "through the API. Not idempotent: every call adds another training.")
    @ApiResponse(responseCode = "200", description = "The training was added")
    @BadRequestResponse
    @UnauthorizedResponse
    @ForbiddenResponse
    @NotFoundResponse
    public void add(@Parameter(hidden = true) Credentials credentials,
                    @Valid @RequestBody AddTrainingRequest request) {
        gym.addTraining(credentials, new NewTraining(request.traineeUsername(), request.trainerUsername(),
                request.trainingName(), request.trainingDate(), request.trainingDuration()));
    }
}
