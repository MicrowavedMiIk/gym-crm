package com.gymcrm.service;

import com.gymcrm.dao.TraineeDao;
import com.gymcrm.dao.TrainerDao;
import com.gymcrm.exception.EntityNotFoundException;
import com.gymcrm.model.Trainee;
import com.gymcrm.model.Trainer;
import com.gymcrm.model.TrainingType;
import com.gymcrm.storage.EntityStorage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class UserProfileFlowTest {

    private TraineeDao traineeDao;
    private TrainerDao trainerDao;
    private TraineeService traineeService;
    private TrainerService trainerService;

    @BeforeEach
    void setUp() {
        traineeDao = new TraineeDao();
        traineeDao.setStorage(new EntityStorage<>("trainees", Trainee.class, Trainee::copy));
        trainerDao = new TrainerDao();
        trainerDao.setStorage(new EntityStorage<>("trainers", Trainer.class, Trainer::copy));

        UsernameGenerator usernameGenerator = new UsernameGenerator();
        usernameGenerator.setLookups(List.of(traineeDao, trainerDao));
        PasswordGenerator passwordGenerator = new RandomPasswordGenerator();

        traineeService = new TraineeService();
        traineeService.setTraineeDao(traineeDao);
        traineeService.setUsernameGenerator(usernameGenerator);
        traineeService.setPasswordGenerator(passwordGenerator);

        trainerService = new TrainerService();
        trainerService.setTrainerDao(trainerDao);
        trainerService.setUsernameGenerator(usernameGenerator);
        trainerService.setPasswordGenerator(passwordGenerator);
    }

    @Test
    void fetchModifyUpdateKeepsUntouchedFields() {
        Trainee created = traineeService.create("Nino", "Beridze", LocalDate.of(1999, 5, 5), "Tbilisi");

        Trainee fetched = traineeService.findById(created.getUserId()).orElseThrow();
        fetched.setAddress("Batumi");
        traineeService.update(fetched);

        Trainee stored = traineeService.findById(created.getUserId()).orElseThrow();
        assertEquals("Batumi", stored.getAddress());
        assertEquals(LocalDate.of(1999, 5, 5), stored.getDateOfBirth());
        assertEquals("Nino", stored.getFirstName());
        assertEquals(created.getUsername(), stored.getUsername());
        assertEquals(created.getPassword(), stored.getPassword());
    }

    @Test
    void updateCannotChangeCredentials() {
        Trainee created = traineeService.create("Nino", "Beridze", null, null);

        Trainee fetched = traineeService.findById(created.getUserId()).orElseThrow();
        fetched.setUsername("someone.else");
        fetched.setPassword("changed");
        traineeService.update(fetched);

        Trainee stored = traineeService.findById(created.getUserId()).orElseThrow();
        assertEquals(created.getUsername(), stored.getUsername());
        assertEquals(created.getPassword(), stored.getPassword());
    }

    @Test
    void rejectedUpdateLeavesStoredRecordUnchanged() {
        Trainee created = traineeService.create("Nino", "Beridze", null, "Tbilisi");

        Trainee broken = traineeService.findById(created.getUserId()).orElseThrow();
        broken.setFirstName(" ");
        broken.setAddress("Nowhere");

        assertThrows(IllegalArgumentException.class, () -> traineeService.update(broken));
        Trainee stored = traineeService.findById(created.getUserId()).orElseThrow();
        assertEquals("Nino", stored.getFirstName());
        assertEquals("Tbilisi", stored.getAddress());
    }

    @Test
    void changingFetchedObjectWithoutUpdateDoesNotTouchStorage() {
        Trainee created = traineeService.create("Nino", "Beridze", null, "Tbilisi");

        Trainee fetched = traineeService.findById(created.getUserId()).orElseThrow();
        fetched.setAddress("Elsewhere");

        assertEquals("Tbilisi", traineeService.findById(created.getUserId()).orElseThrow().getAddress());
    }

    @Test
    void trainerUpdateKeepsSpecializationWhenFetchedFirst() {
        Trainer created = trainerService.create("Levan", "Kapanadze", new TrainingType("Yoga"));

        Trainer fetched = trainerService.findById(created.getUserId()).orElseThrow();
        fetched.setLastName("Kapanadze-Beridze");
        trainerService.update(fetched);

        Trainer stored = trainerService.findById(created.getUserId()).orElseThrow();
        assertEquals("Kapanadze-Beridze", stored.getLastName());
        assertEquals(new TrainingType("Yoga"), stored.getSpecialization());
    }

    @Test
    void updateOfMissingTraineeFails() {
        Trainee ghost = new Trainee();
        ghost.setUserId(99L);
        ghost.setFirstName("A");
        ghost.setLastName("B");

        assertThrows(EntityNotFoundException.class, () -> traineeService.update(ghost));
    }

    @Test
    void usernameUniquenessIgnoresCase() {
        Trainee first = traineeService.create("nino", "beridze", null, null);
        Trainee second = traineeService.create("Nino", "Beridze", null, null);
        Trainer third = trainerService.create("NINO", "BERIDZE", new TrainingType("Yoga"));

        assertEquals("nino.beridze", first.getUsername());
        assertEquals("Nino.Beridze1", second.getUsername());
        assertEquals("NINO.BERIDZE2", third.getUsername());
    }

    @Test
    void traineeAndTrainerIdSequencesAreIndependent() {
        Trainee trainee = traineeService.create("Nino", "Beridze", null, null);
        Trainer trainer = trainerService.create("Levan", "Kapanadze", new TrainingType("Yoga"));
        Trainer secondTrainer = trainerService.create("Dato", "Lomidze", new TrainingType("Yoga"));

        assertEquals(1L, trainee.getUserId());
        assertEquals(1L, trainer.getUserId());
        assertEquals(2L, secondTrainer.getUserId());
    }

    @Test
    void concurrentRegistrationsGetDistinctUsernames() throws Exception {
        int threads = 24;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch start = new CountDownLatch(1);
        try {
            List<Future<String>> results = new ArrayList<>();
            for (int i = 0; i < threads; i++) {
                boolean asTrainee = i % 2 == 0;
                results.add(pool.submit(() -> {
                    start.await();
                    if (asTrainee) {
                        return traineeService.create("Davit", "Maisuradze", null, null).getUsername();
                    }
                    return trainerService.create("Davit", "Maisuradze", new TrainingType("Yoga")).getUsername();
                }));
            }
            start.countDown();

            Set<String> usernames = results.stream().map(UserProfileFlowTest::await).collect(Collectors.toSet());

            assertEquals(threads, usernames.size());
            assertNotEquals(0, traineeDao.findAll().size());
            assertEquals(threads, traineeDao.findAll().size() + trainerDao.findAll().size());
        } finally {
            pool.shutdownNow();
            pool.awaitTermination(5, TimeUnit.SECONDS);
        }
    }

    private static String await(Future<String> future) {
        try {
            return future.get(10, TimeUnit.SECONDS);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
