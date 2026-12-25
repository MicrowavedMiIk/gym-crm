package com.gymcrm.service;

import com.gymcrm.dao.TrainerDao;
import com.gymcrm.model.Trainer;
import com.gymcrm.model.TrainingType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.Assert;

import java.util.List;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class TrainerService {

    private static final String LABEL = "Trainer";

    private final TrainerDao trainerDao;
    private final ProfileManager profileManager;

    public Trainer create(String firstName, String lastName, TrainingType specialization) {
        log.debug("Creating trainer");
        Trainer trainer = new Trainer();
        trainer.setFirstName(firstName);
        trainer.setLastName(lastName);
        Assert.notNull(specialization, "Specialization must not be null");
        trainer.setSpecialization(specialization);
        profileManager.register(trainer, trainerDao);
        log.info("Created trainer id={}", trainer.getUserId());
        return trainer;
    }

    public Trainer update(Trainer profile) {
        Assert.notNull(profile, LABEL + " must not be null");
        Assert.notNull(profile.getSpecialization(), "Specialization must not be null");
        Trainer saved = profileManager.update(profile, trainerDao, LABEL);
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
