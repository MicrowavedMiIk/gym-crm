package com.gymcrm.dao;

import com.gymcrm.model.Training;
import com.gymcrm.storage.EntityStorage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TrainingDaoTest {

    @Mock
    private EntityStorage<Training> storage;
    @InjectMocks
    private TrainingDao dao;

    @Test
    void saveDelegatesToStorage() {
        Training training = new Training();
        when(storage.save(training)).thenReturn(training);

        assertSame(training, dao.save(training));
    }

    @Test
    void findByIdDelegatesToStorage() {
        Training training = new Training();
        when(storage.findById(1L)).thenReturn(Optional.of(training));

        assertSame(training, dao.findById(1L).orElseThrow());
    }

    @Test
    void findAllDelegatesToStorage() {
        List<Training> stored = List.of(new Training());
        when(storage.findAll()).thenReturn(stored);

        assertEquals(stored, dao.findAll());
    }
}
