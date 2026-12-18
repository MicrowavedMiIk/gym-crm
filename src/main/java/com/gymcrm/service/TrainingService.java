package com.gymcrm.service;

import com.gymcrm.dto.Credentials;
import com.gymcrm.dto.NewTraining;
import com.gymcrm.dto.TrainingInfo;
import com.gymcrm.exception.AccessDeniedException;
import com.gymcrm.exception.EntityNotFoundException;
import com.gymcrm.model.Trainee;
import com.gymcrm.model.Trainer;
import com.gymcrm.model.Training;
import com.gymcrm.model.TrainingType;
import com.gymcrm.model.User;
import com.gymcrm.repository.TraineeRepository;
import com.gymcrm.repository.TrainerRepository;
import com.gymcrm.repository.TrainingRepository;
import com.gymcrm.repository.TrainingTypeRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TrainingService {

    private static final Logger log = LoggerFactory.getLogger(TrainingService.class);

    private final TrainingRepository trainings;
    private final TraineeRepository trainees;
    private final TrainerRepository trainers;
    private final TrainingTypeRepository trainingTypes;
    private final AuthenticationService authentication;

    public TrainingService(TrainingRepository trainings, TraineeRepository trainees, TrainerRepository trainers,
                           TrainingTypeRepository trainingTypes, AuthenticationService authentication) {
        this.trainings = trainings;
        this.trainees = trainees;
        this.trainers = trainers;
        this.trainingTypes = trainingTypes;
        this.authentication = authentication;
    }

    @Transactional
    public TrainingInfo add(Credentials credentials, NewTraining request) {
        User caller = authentication.authenticate(credentials);
        Validation.requireNonNull(request, "Training");
        String traineeUsername = Validation.requireText(request.traineeUsername(), "Trainee username");
        String trainerUsername = Validation.requireText(request.trainerUsername(), "Trainer username");
        String name = Validation.requireText(request.name(), "Training name");
        String typeName = Validation.requireText(request.trainingType(), "Training type");
        Validation.requireNonNull(request.date(), "Training date");
        if (request.durationMinutes() <= 0) {
            log.warn("Validation failed: training duration {} is not positive", request.durationMinutes());
            throw new IllegalArgumentException("Training duration must be positive");
        }
        requireParticipant(caller, traineeUsername, trainerUsername);

        Trainee trainee = trainees.findByUsername(traineeUsername).orElseThrow(() -> {
            log.warn("Trainee '{}' not found", traineeUsername);
            return new EntityNotFoundException("Trainee", traineeUsername);
        });
        Trainer trainer = trainers.findByUsername(trainerUsername).orElseThrow(() -> {
            log.warn("Trainer '{}' not found", trainerUsername);
            return new EntityNotFoundException("Trainer", trainerUsername);
        });
        TrainingType type = trainingTypes.findByName(typeName).orElseThrow(() -> {
            log.warn("Training type '{}' not found", typeName);
            return new EntityNotFoundException("Training type", typeName);
        });

        Training training = trainings.save(
                new Training(trainee, trainer, name, type, request.date(), request.durationMinutes()));
        log.info("Added training id={} for trainee '{}' with trainer '{}'",
                training.getId(), traineeUsername, trainerUsername);
        return ProfileMapper.toInfo(training);
    }

    private static void requireParticipant(User caller, String traineeUsername, String trainerUsername) {
        String username = caller.getUsername();
        if (!username.equals(traineeUsername) && !username.equals(trainerUsername)) {
            log.warn("User '{}' tried to add a training for '{}' and '{}'", username, traineeUsername,
                    trainerUsername);
            throw new AccessDeniedException("Only the trainee or the trainer can add a training");
        }
    }
}
