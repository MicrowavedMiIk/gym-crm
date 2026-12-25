package com.gymcrm.service;

import com.gymcrm.dao.TraineeDao;
import com.gymcrm.dao.TrainerDao;
import com.gymcrm.dao.TrainingDao;
import com.gymcrm.exception.EntityNotFoundException;
import com.gymcrm.model.Training;
import com.gymcrm.model.TrainingType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.Assert;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class TrainingService {

    private final TrainingDao trainingDao;
    private final TraineeDao traineeDao;
    private final TrainerDao trainerDao;

    public Training create(Long traineeId, Long trainerId, String name, TrainingType type,
                           LocalDate date, int durationMinutes) {
        log.debug("Creating training for trainee={} and trainer={}", traineeId, trainerId);
        Assert.notNull(traineeId, "Trainee id must not be null");
        Assert.notNull(trainerId, "Trainer id must not be null");
        Assert.hasText(name, "Training name must not be blank");
        Assert.notNull(type, "Training type must not be null");
        Assert.notNull(date, "Training date must not be null");
        Assert.isTrue(durationMinutes > 0, "Training duration must be positive");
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
