package com.gymcrm.dao;

import com.gymcrm.model.Trainee;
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
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TraineeDaoTest {

    @Mock
    private EntityStorage<Trainee> storage;
    @InjectMocks
    private TraineeDao dao;

    @Test
    void saveDelegatesToStorage() {
        Trainee trainee = new Trainee();
        when(storage.save(trainee)).thenReturn(trainee);

        assertSame(trainee, dao.save(trainee));
    }

    @Test
    void findByIdDelegatesToStorage() {
        Trainee trainee = new Trainee();
        when(storage.findById(1L)).thenReturn(Optional.of(trainee));

        assertSame(trainee, dao.findById(1L).orElseThrow());
    }

    @Test
    void findAllDelegatesToStorage() {
        List<Trainee> stored = List.of(new Trainee());
        when(storage.findAll()).thenReturn(stored);

        assertEquals(stored, dao.findAll());
    }

    @Test
    void deleteByIdDelegatesToStorage() {
        when(storage.deleteById(1L)).thenReturn(true);

        assertTrue(dao.deleteById(1L));
        verify(storage).deleteById(1L);
    }

    @Test
    @SuppressWarnings("unchecked")
    void usernameLookupIgnoresCase() {
        Trainee stored = new Trainee();
        stored.setUsername("Nino.Beridze");
        when(storage.anyMatch(any())).thenAnswer(call -> ((Predicate<Trainee>) call.getArgument(0)).test(stored));

        assertTrue(dao.existsByUsername("nino.BERIDZE"));
        assertFalse(dao.existsByUsername("Nobody.Here"));
    }
}
