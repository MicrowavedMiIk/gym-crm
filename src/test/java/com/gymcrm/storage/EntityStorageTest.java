package com.gymcrm.storage;

import com.gymcrm.model.Trainee;
import com.gymcrm.model.Trainer;
import com.gymcrm.model.Training;
import com.gymcrm.model.TrainingType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EntityStorageTest {

    private EntityStorage<Trainee> storage;

    @BeforeEach
    void setUp() {
        storage = new EntityStorage<>("trainees", Trainee.class, Trainee::new);
    }

    @Test
    void assignsSequentialIds() {
        assertEquals(1L, storage.save(new Trainee()).getId());
        assertEquals(2L, storage.save(new Trainee()).getId());
        assertEquals(2, storage.size());
    }

    @Test
    void sequenceContinuesAfterPreloadedIds() {
        Trainee seeded = new Trainee();
        seeded.setUserId(10L);
        storage.save(seeded);

        assertEquals(11L, storage.save(new Trainee()).getId());
    }

    @Test
    void findDeleteAndList() {
        Trainee trainee = storage.save(new Trainee());

        assertTrue(storage.findById(trainee.getId()).isPresent());
        assertTrue(storage.findById(null).isEmpty());
        assertEquals(1, storage.findAll().size());
        assertTrue(storage.deleteById(trainee.getId()));
        assertFalse(storage.deleteById(trainee.getId()));
        assertFalse(storage.deleteById(null));
        assertTrue(storage.findAll().isEmpty());
    }

    @Test
    void exposesMetadata() {
        assertEquals("trainees", storage.getNamespace());
        assertEquals(Trainee.class, storage.getEntityType());
    }

    @Test
    void listIsSortedById() {
        Trainee first = new Trainee();
        first.setUserId(5L);
        Trainee second = new Trainee();
        second.setUserId(2L);
        storage.save(first);
        storage.save(second);

        assertEquals(2L, storage.findAll().get(0).getId());
    }

    @Test
    void storedObjectsAreIsolatedFromCallers() {
        Trainee original = new Trainee();
        original.setFirstName("Nino");
        storage.save(original);
        original.setFirstName("Changed");

        Trainee found = storage.findById(original.getId()).orElseThrow();
        assertEquals("Nino", found.getFirstName());
        assertNotSame(original, found);

        found.setFirstName("Other");
        assertEquals("Nino", storage.findById(original.getId()).orElseThrow().getFirstName());
        assertEquals("Nino", storage.findAll().get(0).getFirstName());
    }

    @Test
    void copiesKeepEveryField() {
        Trainee original = new Trainee();
        original.setUserId(3L);
        original.setFirstName("Nino");
        original.setLastName("Beridze");
        original.setUsername("Nino.Beridze");
        original.setPassword("pw");
        original.setActive(false);
        original.setDateOfBirth(LocalDate.of(2000, 1, 2));
        original.setAddress("Tbilisi");
        storage.save(original);

        Trainee copy = storage.findById(3L).orElseThrow();

        assertAllFieldsEqual(original, copy);
    }

    @Test
    void copiesKeepEveryTrainerAndTrainingField() {
        Trainer trainer = new Trainer();
        trainer.setFirstName("Levan");
        trainer.setSpecialization(new TrainingType("Yoga"));
        EntityStorage<Trainer> trainers = new EntityStorage<>("trainers", Trainer.class, Trainer::new);
        trainers.save(trainer);
        assertAllFieldsEqual(trainer, trainers.findById(trainer.getId()).orElseThrow());

        Training training = new Training();
        training.setTraineeId(1L);
        training.setTrainerId(2L);
        training.setTrainingName("Flow");
        training.setTrainingType(new TrainingType("Yoga"));
        training.setTrainingDate(LocalDate.of(2026, 3, 4));
        training.setDurationMinutes(45);
        EntityStorage<Training> trainings = new EntityStorage<>("trainings", Training.class, Training::new);
        trainings.save(training);
        assertAllFieldsEqual(training, trainings.findById(training.getId()).orElseThrow());
    }

    @Test
    void anyMatchChecksStoredRecords() {
        Trainee trainee = new Trainee();
        trainee.setUsername("Nino.Beridze");
        storage.save(trainee);

        assertTrue(storage.anyMatch(stored -> "Nino.Beridze".equals(stored.getUsername())));
        assertFalse(storage.anyMatch(stored -> "x".equals(stored.getUsername())));
    }

    // Walks the class hierarchy so that a newly added field is checked too.
    private static void assertAllFieldsEqual(Object expected, Object actual) {
        assertNotSame(expected, actual);
        for (Class<?> type = expected.getClass(); type != Object.class; type = type.getSuperclass()) {
            for (Field field : type.getDeclaredFields()) {
                field.setAccessible(true);
                try {
                    assertEquals(field.get(expected), field.get(actual), field.getName());
                } catch (IllegalAccessException e) {
                    throw new AssertionError(e);
                }
            }
        }
    }
}
