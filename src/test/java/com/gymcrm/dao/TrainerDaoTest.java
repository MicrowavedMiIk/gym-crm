package com.gymcrm.dao;

import com.gymcrm.model.Trainer;
import com.gymcrm.storage.EntityStorage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.function.Predicate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TrainerDaoTest {

    @Mock
    private EntityStorage<Trainer> storage;
    @InjectMocks
    private TrainerDao dao;

    @Test
    void saveDelegatesToStorage() {
        Trainer trainer = new Trainer();
        when(storage.save(trainer)).thenReturn(trainer);

        assertSame(trainer, dao.save(trainer));
    }

    @Test
    void findByIdDelegatesToStorage() {
        Trainer trainer = new Trainer();
        when(storage.findById(1L)).thenReturn(Optional.of(trainer));

        assertSame(trainer, dao.findById(1L).orElseThrow());
    }

    @Test
    void findAllDelegatesToStorage() {
        List<Trainer> stored = List.of(new Trainer());
        when(storage.findAll()).thenReturn(stored);

        assertEquals(stored, dao.findAll());
    }

    @Test
    @SuppressWarnings("unchecked")
    void usernameLookupIgnoresCase() {
        Trainer stored = new Trainer();
        stored.setUsername("Nino.Beridze");
        when(storage.anyMatch(any())).thenAnswer(call -> ((Predicate<Trainer>) call.getArgument(0)).test(stored));

        assertTrue(dao.existsByUsername("nino.BERIDZE"));
        assertFalse(dao.existsByUsername("Nobody.Here"));
    }
}
