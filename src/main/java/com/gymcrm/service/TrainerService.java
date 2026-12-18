package com.gymcrm.service;

import com.gymcrm.dao.TrainerDao;
import com.gymcrm.model.Trainer;
import com.gymcrm.model.TrainingType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class TrainerService extends AbstractUserService<Trainer> {

    private static final String LABEL = "Trainer";
    private static final Logger log = LoggerFactory.getLogger(TrainerService.class);

    private TrainerDao trainerDao;

    @Autowired
    public void setTrainerDao(TrainerDao trainerDao) {
        this.trainerDao = trainerDao;
    }

    public Trainer create(String firstName, String lastName, TrainingType specialization) {
        log.debug("Creating trainer");
        Trainer trainer = new Trainer();
        trainer.setFirstName(Validation.requireText(firstName, "First name"));
        trainer.setLastName(Validation.requireText(lastName, "Last name"));
        trainer.setSpecialization(Validation.requireNonNull(specialization, "Specialization"));
        register(trainer, trainerDao);
        log.info("Created trainer id={}", trainer.getUserId());
        return trainer;
    }

    public Trainer update(Trainer profile) {
        Validation.requireNonNull(profile, LABEL);
        Validation.requireNonNull(profile.getSpecialization(), "Specialization");
        Trainer saved = saveChanges(profile, trainerDao, LABEL);
        log.info("Updated trainer id={}", saved.getUserId());
        return saved;
    }

    public Optional<Trainer> findById(Long id) {
        log.debug("Selecting trainer id={}", id);
        return trainerDao.findById(id);
    }

    public List<Trainer> findAll() {
        log.debug("Selecting all trainers");
        return trainerDao.findAll();
    }
}
