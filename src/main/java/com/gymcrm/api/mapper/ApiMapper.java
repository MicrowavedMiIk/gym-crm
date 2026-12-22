package com.gymcrm.api.mapper;

import com.gymcrm.api.dto.TraineeProfileResponse;
import com.gymcrm.api.dto.TraineeResponse;
import com.gymcrm.api.dto.TraineeTrainingResponse;
import com.gymcrm.api.dto.TrainerProfileResponse;
import com.gymcrm.api.dto.TrainerResponse;
import com.gymcrm.api.dto.TrainerTrainingResponse;
import com.gymcrm.api.dto.TrainingTypeResponse;
import com.gymcrm.dto.TraineeProfile;
import com.gymcrm.dto.TraineeSummary;
import com.gymcrm.dto.TrainerProfile;
import com.gymcrm.dto.TrainerSummary;
import com.gymcrm.dto.TrainingInfo;
import com.gymcrm.dto.TrainingTypeInfo;

import java.util.List;

public final class ApiMapper {

    private ApiMapper() {
    }

    public static TrainerResponse toResponse(TrainerSummary trainer) {
        return new TrainerResponse(trainer.username(), trainer.firstName(), trainer.lastName(),
                trainer.specialization());
    }

    public static List<TrainerResponse> toTrainerResponses(List<TrainerSummary> trainers) {
        return trainers.stream().map(ApiMapper::toResponse).toList();
    }

    public static TraineeResponse toResponse(TraineeSummary trainee) {
        return new TraineeResponse(trainee.username(), trainee.firstName(), trainee.lastName());
    }

    public static TraineeProfileResponse toResponse(TraineeProfile profile) {
        return new TraineeProfileResponse(profile.username(), profile.firstName(), profile.lastName(),
                profile.dateOfBirth(), profile.address(), profile.active(), toTrainerResponses(profile.trainers()));
    }

    public static TrainerProfileResponse toResponse(TrainerProfile profile) {
        return new TrainerProfileResponse(profile.username(), profile.firstName(), profile.lastName(),
                profile.specialization(), profile.active(),
                profile.trainees().stream().map(ApiMapper::toResponse).toList());
    }

    public static TraineeTrainingResponse toTraineeTraining(TrainingInfo info) {
        return new TraineeTrainingResponse(info.name(), info.date(), info.trainingType(), info.durationMinutes(),
                info.trainerName());
    }

    public static TrainerTrainingResponse toTrainerTraining(TrainingInfo info) {
        return new TrainerTrainingResponse(info.name(), info.date(), info.trainingType(), info.durationMinutes(),
                info.traineeName());
    }

    public static TrainingTypeResponse toResponse(TrainingTypeInfo type) {
        return new TrainingTypeResponse(type.id(), type.name());
    }
}
