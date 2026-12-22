package com.gymcrm.service;

import com.gymcrm.dto.Credentials;
import com.gymcrm.dto.TraineeProfile;
import com.gymcrm.dto.TraineeTrainingCriteria;
import com.gymcrm.dto.TraineeUpdate;
import com.gymcrm.dto.TrainerSummary;
import com.gymcrm.dto.TrainingInfo;
import com.gymcrm.exception.EntityNotFoundException;
import com.gymcrm.model.Trainee;
import com.gymcrm.model.Trainer;
import com.gymcrm.model.User;
import com.gymcrm.repository.TraineeRepository;
import com.gymcrm.repository.TrainerRepository;
import com.gymcrm.repository.TrainingRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Service
public class TraineeService {

    private static final Logger log = LoggerFactory.getLogger(TraineeService.class);

    private final TraineeRepository trainees;
    private final TrainerRepository trainers;
    private final TrainingRepository trainings;
    private final AuthenticationService authentication;
    private final AccountManager accounts;
    private final UserRegistrar registrar;

    public TraineeService(TraineeRepository trainees, TrainerRepository trainers, TrainingRepository trainings,
                          AuthenticationService authentication, AccountManager accounts,
                          UserRegistrar registrar) {
        this.trainees = trainees;
        this.trainers = trainers;
        this.trainings = trainings;
        this.authentication = authentication;
        this.accounts = accounts;
        this.registrar = registrar;
    }

    public Credentials create(String firstName, String lastName, LocalDate dateOfBirth, String address) {
        String first = Validation.requireText(firstName, "First name");
        String last = Validation.requireText(lastName, "Last name");
        Validation.requireNotInFuture(dateOfBirth, "Date of birth");
        log.debug("Creating trainee profile");
        return registrar.register(first, last, user -> {
            Trainee trainee = new Trainee();
            trainee.setUser(user);
            trainee.setDateOfBirth(dateOfBirth);
            trainee.setAddress(address);
            trainees.save(trainee);
        });
    }

    @Transactional(readOnly = true)
    public TraineeProfile findByUsername(Credentials credentials, String username) {
        Trainee caller = authentication.authenticateTrainee(credentials);
        AccessRules.requireSelf(caller.getUser(), username);
        Trainee trainee = trainees.findWithTrainersByUsername(username)
                .orElseThrow(() -> new EntityNotFoundException("Trainee", username));
        log.debug("Selected trainee '{}'", username);
        return ProfileMapper.toProfile(trainee);
    }

    @Transactional
    public TraineeProfile update(Credentials credentials, String username, TraineeUpdate update) {
        Trainee trainee = authentication.authenticateTrainee(credentials);
        AccessRules.requireSelf(trainee.getUser(), username);
        Validation.requireNonNull(update, "Update");
        AccessRules.requireSelf(trainee.getUser(), update.username());
        String first = Validation.requireText(update.firstName(), "First name");
        String last = Validation.requireText(update.lastName(), "Last name");
        Validation.requireNotInFuture(update.dateOfBirth(), "Date of birth");
        User user = trainee.getUser();
        user.setFirstName(first);
        user.setLastName(last);
        trainee.setDateOfBirth(update.dateOfBirth());
        trainee.setAddress(update.address());
        accounts.setActive(user, update.active());
        log.info("Updated trainee '{}'", user.getUsername());
        return ProfileMapper.toProfile(trainee);
    }

    @Transactional
    public void delete(Credentials credentials, String username) {
        Trainee trainee = authentication.authenticateTrainee(credentials);
        AccessRules.requireSelf(trainee.getUser(), username);
        trainees.delete(trainee);
        log.info("Deleted trainee '{}' with all of their trainings", username);
    }

    @Transactional(readOnly = true)
    public List<TrainingInfo> findTrainings(Credentials credentials, String username,
                                            TraineeTrainingCriteria criteria) {
        Trainee trainee = authentication.authenticateTrainee(credentials);
        AccessRules.requireSelf(trainee.getUser(), username);
        Validation.requireValidRange(criteria.from(), criteria.to());
        List<TrainingInfo> found = trainings.findForTrainee(username, criteria).stream()
                .map(ProfileMapper::toInfo)
                .toList();
        log.debug("Found {} trainings for trainee '{}'", found.size(), username);
        return found;
    }

    @Transactional(readOnly = true)
    public List<TrainerSummary> findUnassignedTrainers(Credentials credentials, String username) {
        Trainee trainee = authentication.authenticateTrainee(credentials);
        AccessRules.requireSelf(trainee.getUser(), username);
        return trainers.findNotAssignedTo(trainee.getId()).stream()
                .map(ProfileMapper::toSummary)
                .toList();
    }

    @Transactional
    public List<TrainerSummary> updateTrainers(Credentials credentials, String username,
                                               Collection<String> trainerUsernames) {
        Trainee trainee = authentication.authenticateTrainee(credentials);
        AccessRules.requireSelf(trainee.getUser(), username);
        Validation.requireNonNull(trainerUsernames, "Trainer usernames");
        Set<String> wanted = new LinkedHashSet<>();
        trainerUsernames.forEach(name -> wanted.add(Validation.requireText(name, "Trainer username")));
        List<Trainer> found = wanted.isEmpty() ? List.of() : trainers.findByUsernames(wanted);
        if (found.size() != wanted.size()) {
            found.forEach(trainer -> wanted.remove(trainer.getUser().getUsername()));
            log.warn("Cannot update trainers of '{}': unknown trainers {}", username, wanted);
            throw new EntityNotFoundException("Trainer", String.join(", ", wanted));
        }
        trainee.replaceTrainers(found);
        log.info("Trainee '{}' now has {} trainers", username, found.size());
        return found.stream().map(ProfileMapper::toSummary).toList();
    }
}
