package com.gymcrm.dao;

import com.gymcrm.model.Trainee;
import com.gymcrm.model.Trainer;
import com.gymcrm.model.Training;
import com.gymcrm.storage.EntityStorage;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DaoTest {

    @Test
    void traineeDaoCrudAndCaseInsensitiveUsernameLookup() {
        TraineeDao dao = new TraineeDao();
        dao.setStorage(new EntityStorage<>("trainees", Trainee.class, Trainee::copy));
        Trainee trainee = new Trainee();
        trainee.setUsername("Tamar.Gelashvili");
        dao.save(trainee);

        assertTrue(dao.existsByUsername("tamar.gelashvili"));
        assertFalse(dao.existsByUsername("Nobody.Here"));
        assertTrue(dao.findById(trainee.getId()).isPresent());
        assertEquals(1, dao.findAll().size());
        assertTrue(dao.deleteById(trainee.getId()));
        assertTrue(dao.findAll().isEmpty());
    }

    @Test
    void trainerDaoUsernameLookup() {
        TrainerDao dao = new TrainerDao();
        dao.setStorage(new EntityStorage<>("trainers", Trainer.class, Trainer::copy));
        Trainer trainer = new Trainer();
        trainer.setUsername("Levan.Kapanadze");
        dao.save(trainer);

        assertTrue(dao.existsByUsername("LEVAN.KAPANADZE"));
        assertFalse(dao.existsByUsername("x"));
    }

    @Test
    void trainingDaoSaves() {
        TrainingDao dao = new TrainingDao();
        dao.setStorage(new EntityStorage<>("trainings", Training.class, Training::copy));

        Training training = dao.save(new Training());

        assertNotNull(training.getId());
        assertTrue(dao.findById(training.getId()).isPresent());
    }

    @Test
    void daoReturnsCopiesNotStoredInstances() {
        TraineeDao dao = new TraineeDao();
        dao.setStorage(new EntityStorage<>("trainees", Trainee.class, Trainee::copy));
        Trainee trainee = new Trainee();
        trainee.setUsername("Nino.Beridze");
        dao.save(trainee);

        Trainee found = dao.findById(trainee.getId()).orElseThrow();
        found.setUsername("hacked");

        assertEquals("Nino.Beridze", dao.findById(trainee.getId()).orElseThrow().getUsername());
        assertTrue(dao.existsByUsername("Nino.Beridze"));
    }
}
