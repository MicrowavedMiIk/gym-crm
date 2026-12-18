package com.gymcrm.facade;

import com.gymcrm.model.Trainee;
import com.gymcrm.model.Trainer;
import com.gymcrm.model.Training;
import com.gymcrm.model.TrainingType;
import com.gymcrm.service.TraineeService;
import com.gymcrm.service.TrainerService;
import com.gymcrm.service.TrainingService;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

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

    public Trainee createTrainee(String firstName, String lastName, LocalDate dateOfBirth, String address) {
        return traineeService.create(firstName, lastName, dateOfBirth, address);
    }

    public Trainee updateTrainee(Trainee trainee) {
        return traineeService.update(trainee);
    }

    public void deleteTrainee(Long id) {
        traineeService.delete(id);
    }

    public Optional<Trainee> getTrainee(Long id) {
        return traineeService.findById(id);
    }

    public List<Trainee> listTrainees() {
        return traineeService.findAll();
    }

    public Trainer createTrainer(String firstName, String lastName, TrainingType specialization) {
        return trainerService.create(firstName, lastName, specialization);
    }

    public Trainer updateTrainer(Trainer trainer) {
        return trainerService.update(trainer);
    }

    public Optional<Trainer> getTrainer(Long id) {
        return trainerService.findById(id);
    }

    public List<Trainer> listTrainers() {
        return trainerService.findAll();
    }

    public Training createTraining(Long traineeId, Long trainerId, String name, TrainingType type,
                                   LocalDate date, int durationMinutes) {
        return trainingService.create(traineeId, trainerId, name, type, date, durationMinutes);
    }

    public Optional<Training> getTraining(Long id) {
        return trainingService.findById(id);
    }

    public List<Training> listTrainings() {
        return trainingService.findAll();
    }
}
