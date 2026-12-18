package com.gymcrm.service;

import com.gymcrm.dao.TraineeDao;
import com.gymcrm.dao.TrainerDao;
import com.gymcrm.dao.TrainingDao;
import com.gymcrm.exception.EntityNotFoundException;
import com.gymcrm.model.Training;
import com.gymcrm.model.TrainingType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Service
public class TrainingService {

    private static final Logger log = LoggerFactory.getLogger(TrainingService.class);

    private TrainingDao trainingDao;
    private TraineeDao traineeDao;
    private TrainerDao trainerDao;

    @Autowired
    public void setTrainingDao(TrainingDao trainingDao) {
        this.trainingDao = trainingDao;
    }

    @Autowired
    public void setTraineeDao(TraineeDao traineeDao) {
        this.traineeDao = traineeDao;
    }

    @Autowired
    public void setTrainerDao(TrainerDao trainerDao) {
        this.trainerDao = trainerDao;
    }

    public Training create(Long traineeId, Long trainerId, String name, TrainingType type,
                           LocalDate date, int durationMinutes) {
        log.debug("Creating training for trainee={} and trainer={}", traineeId, trainerId);
        Validation.requireNonNull(traineeId, "Trainee id");
        Validation.requireNonNull(trainerId, "Trainer id");
        Validation.requireText(name, "Training name");
        Validation.requireNonNull(type, "Training type");
        Validation.requireNonNull(date, "Training date");
        if (durationMinutes <= 0) {
            log.warn("Validation failed: training duration {} is not positive", durationMinutes);
            throw new IllegalArgumentException("Training duration must be positive");
        }
        requireParticipant(traineeDao.findById(traineeId).isPresent(), "Trainee", traineeId);
        requireParticipant(trainerDao.findById(trainerId).isPresent(), "Trainer", trainerId);

        Training training = new Training();
        training.setTraineeId(traineeId);
        training.setTrainerId(trainerId);
        training.setTrainingName(name.trim());
        training.setTrainingType(type);
        training.setTrainingDate(date);
        training.setDurationMinutes(durationMinutes);
        trainingDao.save(training);
        log.info("Created training id={} (trainee={}, trainer={})", training.getId(), traineeId, trainerId);
        return training;
    }

    public Optional<Training> findById(Long id) {
        log.debug("Selecting training id={}", id);
        return trainingDao.findById(id);
    }

    public List<Training> findAll() {
        log.debug("Selecting all trainings");
        return trainingDao.findAll();
    }

    private static void requireParticipant(boolean exists, String label, Long id) {
        if (!exists) {
            log.warn("Cannot create training: {} with id={} not found", label, id);
            throw new EntityNotFoundException(label, id);
        }
    }
}
