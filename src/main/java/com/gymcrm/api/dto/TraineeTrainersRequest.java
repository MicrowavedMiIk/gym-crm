package com.gymcrm.api.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record TraineeTrainersRequest(@NotNull List<@NotNull @Valid TrainerReference> trainers) {
}
