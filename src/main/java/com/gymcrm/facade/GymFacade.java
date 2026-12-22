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
import com.gymcrm.dto.TrainingTypeInfo;
import com.gymcrm.service.AccountService;
import com.gymcrm.service.Role;
import com.gymcrm.service.TraineeService;
import com.gymcrm.service.TrainerService;
import com.gymcrm.service.TrainingService;
import com.gymcrm.service.TrainingTypeService;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

@Component
public class GymFacade {

    private final TraineeService traineeService;
    private final TrainerService trainerService;
    private final TrainingService trainingService;
    private final AccountService accountService;
    private final TrainingTypeService trainingTypeService;

    public GymFacade(TraineeService traineeService, TrainerService trainerService,
                     TrainingService trainingService, AccountService accountService,
                     TrainingTypeService trainingTypeService) {
        this.traineeService = traineeService;
        this.trainerService = trainerService;
        this.trainingService = trainingService;
        this.accountService = accountService;
        this.trainingTypeService = trainingTypeService;
    }

    public void login(Credentials credentials) {
        accountService.login(credentials);
    }

    public void changePassword(Credentials credentials, String newPassword) {
        accountService.changePassword(credentials, newPassword);
    }

    public void setTraineeActive(Credentials credentials, String username, boolean active) {
        accountService.changeActivation(credentials, username, Role.TRAINEE, active);
    }

    public void setTrainerActive(Credentials credentials, String username, boolean active) {
        accountService.changeActivation(credentials, username, Role.TRAINER, active);
    }

    public List<TrainingTypeInfo> getTrainingTypes(Credentials credentials) {
        return trainingTypeService.findAll(credentials);
    }

    public Credentials createTrainer(String firstName, String lastName, String specialization) {
        return trainerService.create(firstName, lastName, specialization);
    }

    public Credentials createTrainee(String firstName, String lastName, LocalDate dateOfBirth, String address) {
        return traineeService.create(firstName, lastName, dateOfBirth, address);
    }

    public TrainerProfile getTrainerByUsername(Credentials credentials, String username) {
        return trainerService.findByUsername(credentials, username);
    }

    public TraineeProfile getTraineeByUsername(Credentials credentials, String username) {
        return traineeService.findByUsername(credentials, username);
    }

    public TrainerProfile updateTrainer(Credentials credentials, String username, TrainerUpdate update) {
        return trainerService.update(credentials, username, update);
    }

    public TraineeProfile updateTrainee(Credentials credentials, String username, TraineeUpdate update) {
        return traineeService.update(credentials, username, update);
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
