package com.gymcrm.storage;

import com.gymcrm.model.Trainee;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EntityStorageTest {

    private EntityStorage<Trainee> storage;

    @BeforeEach
    void setUp() {
        storage = new EntityStorage<>("trainees", Trainee.class, Trainee::copy);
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
}
