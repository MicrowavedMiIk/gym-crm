package com.gymcrm.service;

import com.gymcrm.dto.TraineeProfile;
import com.gymcrm.dto.TraineeSummary;
import com.gymcrm.dto.TrainerProfile;
import com.gymcrm.dto.TrainerSummary;
import com.gymcrm.dto.TrainingInfo;
import com.gymcrm.model.Trainee;
import com.gymcrm.model.Trainer;
import com.gymcrm.model.Training;
import com.gymcrm.model.User;

import java.util.Comparator;
import java.util.List;

final class ProfileMapper {

    private ProfileMapper() {
    }

    static TrainerSummary toSummary(Trainer trainer) {
        User user = trainer.getUser();
        return new TrainerSummary(user.getUsername(), user.getFirstName(), user.getLastName(),
                trainer.getSpecialization().getName());
    }

    static TraineeSummary toSummary(Trainee trainee) {
        User user = trainee.getUser();
        return new TraineeSummary(user.getUsername(), user.getFirstName(), user.getLastName());
    }

    static TraineeProfile toProfile(Trainee trainee) {
        User user = trainee.getUser();
        List<TrainerSummary> trainers = trainee.getTrainers().stream()
                .sorted(Comparator.comparing(Trainer::getId))
                .map(ProfileMapper::toSummary)
                .toList();
        return new TraineeProfile(user.getUsername(), user.getFirstName(), user.getLastName(),
                trainee.getDateOfBirth(), trainee.getAddress(), user.isActive(), trainers);
    }

    static TrainerProfile toProfile(Trainer trainer, List<Trainee> trainees) {
        User user = trainer.getUser();
        return new TrainerProfile(user.getUsername(), user.getFirstName(), user.getLastName(),
                trainer.getSpecialization().getName(), user.isActive(),
                trainees.stream().map(ProfileMapper::toSummary).toList());
    }

    static TrainingInfo toInfo(Training training) {
        return new TrainingInfo(training.getTrainingName(), training.getTrainingDate(),
                training.getTrainingType().getName(), training.getDuration(),
                fullName(training.getTrainee().getUser()), fullName(training.getTrainer().getUser()));
    }

    private static String fullName(User user) {
        return user.getFirstName() + " " + user.getLastName();
    }
}
