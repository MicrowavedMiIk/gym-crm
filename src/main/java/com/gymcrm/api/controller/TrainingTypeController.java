package com.gymcrm.api.controller;

import com.gymcrm.api.docs.UnauthorizedResponse;
import com.gymcrm.api.dto.TrainingTypeResponse;
import com.gymcrm.api.mapper.ApiMapper;
import com.gymcrm.config.OpenApiConfig;
import com.gymcrm.dto.Credentials;
import com.gymcrm.facade.GymFacade;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/training-types")
@Tag(name = "Training types", description = "The fixed list of training types")
@SecurityRequirement(name = OpenApiConfig.BASIC_AUTH)
public class TrainingTypeController {

    private final GymFacade gym;

    public TrainingTypeController(GymFacade gym) {
        this.gym = gym;
    }

    @GetMapping
    @Operation(summary = "List the training types",
            description = "The list is constant and cannot be changed through the API. Safe and idempotent.")
    @ApiResponse(responseCode = "200", description = "All training types")
    @UnauthorizedResponse
    public List<TrainingTypeResponse> getAll(@Parameter(hidden = true) Credentials credentials) {
        return gym.getTrainingTypes(credentials).stream().map(ApiMapper::toResponse).toList();
    }
}
