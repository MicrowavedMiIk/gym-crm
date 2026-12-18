package com.gymcrm.service;

import com.gymcrm.dto.Credentials;
import com.gymcrm.dto.TrainerProfile;
import com.gymcrm.dto.TrainerTrainingCriteria;
import com.gymcrm.dto.TrainerUpdate;
import com.gymcrm.dto.TrainingInfo;
import com.gymcrm.exception.AccessDeniedException;
import com.gymcrm.exception.EntityNotFoundException;
import com.gymcrm.model.Trainer;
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

import java.util.List;

@Service
public class TrainerService {

    private static final Logger log = LoggerFactory.getLogger(TrainerService.class);

    private final TrainerRepository trainers;
    private final TraineeRepository trainees;
    private final TrainingRepository trainings;
    private final TrainingTypeRepository trainingTypes;
    private final AuthenticationService authentication;
    private final AccountManager accounts;
    private final UserRegistrar registrar;

    public TrainerService(TrainerRepository trainers, TraineeRepository trainees, TrainingRepository trainings,
                          TrainingTypeRepository trainingTypes, AuthenticationService authentication,
                          AccountManager accounts, UserRegistrar registrar) {
        this.trainers = trainers;
        this.trainees = trainees;
        this.trainings = trainings;
        this.trainingTypes = trainingTypes;
        this.authentication = authentication;
        this.accounts = accounts;
        this.registrar = registrar;
    }

    public Credentials create(String firstName, String lastName, String specialization) {
        String first = Validation.requireText(firstName, "First name");
        String last = Validation.requireText(lastName, "Last name");
        String typeName = Validation.requireText(specialization, "Specialization");
        log.debug("Creating trainer profile");
        return registrar.register(first, last, user -> {
            Trainer trainer = new Trainer();
            trainer.setUser(user);
            trainer.setSpecialization(requireType(typeName));
            trainers.save(trainer);
        });
    }

    @Transactional(readOnly = true)
    public boolean credentialsMatch(Credentials credentials) {
        return authentication.trainerCredentialsMatch(credentials);
    }

    @Transactional(readOnly = true)
    public TrainerProfile findByUsername(Credentials credentials, String username) {
        authentication.authenticateTrainer(credentials);
        Validation.requireText(username, "Username");
        Trainer trainer = trainers.findByUsername(username).orElseThrow(() -> {
            log.warn("Trainer '{}' not found", username);
            return new EntityNotFoundException("Trainer", username);
        });
        log.debug("Selected trainer '{}'", username);
        return ProfileMapper.toProfile(trainer, trainees.findByTrainerId(trainer.getId()));
    }

    @Transactional
    public void changePassword(Credentials credentials, String newPassword) {
        Trainer trainer = authentication.authenticateTrainer(credentials);
        accounts.changePassword(trainer.getUser(), newPassword);
    }

    @Transactional
    public TrainerProfile update(Credentials credentials, TrainerUpdate update) {
        Trainer trainer = authentication.authenticateTrainer(credentials);
        Validation.requireNonNull(update, "Update");
        String first = Validation.requireText(update.firstName(), "First name");
        String last = Validation.requireText(update.lastName(), "Last name");
        String typeName = Validation.requireText(update.specialization(), "Specialization");
        TrainingType type = requireType(typeName);
        User user = trainer.getUser();
        user.setFirstName(first);
        user.setLastName(last);
        trainer.setSpecialization(type);
        log.info("Updated trainer '{}'", user.getUsername());
        return ProfileMapper.toProfile(trainer, trainees.findByTrainerId(trainer.getId()));
    }

    @Transactional
    public boolean toggleActive(Credentials credentials) {
        Trainer trainer = authentication.authenticateTrainerIgnoringStatus(credentials);
        return accounts.toggleActive(trainer.getUser());
    }

    @Transactional(readOnly = true)
    public List<TrainingInfo> findTrainings(Credentials credentials, String username,
                                            TrainerTrainingCriteria criteria) {
        Trainer trainer = authentication.authenticateTrainer(credentials);
        if (username == null || !trainer.getUser().getUsername().equals(username)) {
            log.warn("User '{}' tried to access the trainings of '{}'", trainer.getUser().getUsername(), username);
            throw new AccessDeniedException("A trainer can only access their own data");
        }
        TrainerTrainingCriteria effective = criteria == null ? TrainerTrainingCriteria.none() : criteria;
        Validation.requireValidRange(effective.from(), effective.to());
        List<TrainingInfo> found = trainings.findForTrainer(username, effective).stream()
                .map(ProfileMapper::toInfo)
                .toList();
        log.debug("Found {} trainings for trainer '{}'", found.size(), username);
        return found;
    }

    private TrainingType requireType(String name) {
        return trainingTypes.findByName(name).orElseThrow(() -> {
            log.warn("Training type '{}' not found", name);
            return new EntityNotFoundException("Training type", name);
        });
    }
}
