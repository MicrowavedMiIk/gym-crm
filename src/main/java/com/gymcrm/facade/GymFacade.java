package com.gymcrm.facade;

import com.gymcrm.dto.Credentials;
import com.gymcrm.dto.NewTraining;
import com.gymcrm.dto.TraineeProfile;
import com.gymcrm.dto.TraineeTrainingCriteria;
import com.gymcrm.dto.TraineeUpdate;
import com.gymcrm.dto.TrainerProfile;
import com.gymcrm.dto.TrainerSummary;
import com.gymcrm.dto.TrainerTrainingCriteria;
import com.gymcrm.dto.TrainerUpdate;
import com.gymcrm.dto.TrainingInfo;
import com.gymcrm.service.TraineeService;
import com.gymcrm.service.TrainerService;
import com.gymcrm.service.TrainingService;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

@Component
public class GymFacade {

    private final TraineeService traineeService;
    private final TrainerService trainerService;
    private final TrainingService trainingService;

    public GymFacade(TraineeService traineeService, TrainerService trainerService,
                     TrainingService trainingService) {
        this.traineeService = traineeService;
        this.trainerService = trainerService;
        this.trainingService = trainingService;
    }

    public Credentials createTrainer(String firstName, String lastName, String specialization) {
        return trainerService.create(firstName, lastName, specialization);
    }

    public Credentials createTrainee(String firstName, String lastName, LocalDate dateOfBirth, String address) {
        return traineeService.create(firstName, lastName, dateOfBirth, address);
    }

    public boolean traineeCredentialsMatch(Credentials credentials) {
        return traineeService.credentialsMatch(credentials);
    }

    public boolean trainerCredentialsMatch(Credentials credentials) {
        return trainerService.credentialsMatch(credentials);
    }

    public TrainerProfile getTrainerByUsername(Credentials credentials, String username) {
        return trainerService.findByUsername(credentials, username);
    }

    public TraineeProfile getTraineeByUsername(Credentials credentials, String username) {
        return traineeService.findByUsername(credentials, username);
    }

    public void changeTraineePassword(Credentials credentials, String newPassword) {
        traineeService.changePassword(credentials, newPassword);
    }

    public void changeTrainerPassword(Credentials credentials, String newPassword) {
        trainerService.changePassword(credentials, newPassword);
    }

    public TrainerProfile updateTrainer(Credentials credentials, TrainerUpdate update) {
        return trainerService.update(credentials, update);
    }

    public TraineeProfile updateTrainee(Credentials credentials, TraineeUpdate update) {
        return traineeService.update(credentials, update);
    }

    public boolean switchTraineeActivation(Credentials credentials) {
        return traineeService.toggleActive(credentials);
    }

    public boolean switchTrainerActivation(Credentials credentials) {
        return trainerService.toggleActive(credentials);
    }

    public void deleteTrainee(Credentials credentials, String username) {
        traineeService.delete(credentials, username);
    }

    public List<TrainingInfo> getTraineeTrainings(Credentials credentials, String username,
                                                  TraineeTrainingCriteria criteria) {
        return traineeService.findTrainings(credentials, username, criteria);
    }

    public List<TrainingInfo> getTrainerTrainings(Credentials credentials, String username,
                                                  TrainerTrainingCriteria criteria) {
        return trainerService.findTrainings(credentials, username, criteria);
    }

    public TrainingInfo addTraining(Credentials credentials, NewTraining training) {
        return trainingService.add(credentials, training);
    }

    public List<TrainerSummary> getUnassignedTrainers(Credentials credentials, String traineeUsername) {
        return traineeService.findUnassignedTrainers(credentials, traineeUsername);
    }

    public List<TrainerSummary> updateTraineeTrainers(Credentials credentials, String traineeUsername,
                                                      Collection<String> trainerUsernames) {
        return traineeService.updateTrainers(credentials, traineeUsername, trainerUsernames);
    }
}
