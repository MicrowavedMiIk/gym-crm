package com.gymcrm.service;

import com.gymcrm.dao.TrainerDao;
import com.gymcrm.model.Trainer;
import com.gymcrm.model.TrainingType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TrainerServiceTest {

    @Mock
    private TrainerDao dao;
    @Mock
    private ProfileManager profileManager;
    @InjectMocks
    private TrainerService service;

    @Test
    void createBuildsProfileAndRegistersIt() {
        TrainingType strength = new TrainingType("Strength");

        Trainer created = service.create("Levan", "Kapanadze", strength);

        assertEquals("Levan", created.getFirstName());
        assertEquals(strength, created.getSpecialization());
        verify(profileManager).register(created, dao);
    }

    @Test
    void createAndUpdateRequireSpecialization() {
        assertThrows(IllegalArgumentException.class, () -> service.create("Levan", "Kapanadze", null));
        assertThrows(IllegalArgumentException.class, () -> service.update(null));
        assertThrows(IllegalArgumentException.class, () -> service.update(new Trainer()));
    }

    @Test
    void updateDelegatesToProfileManager() {
        Trainer changes = new Trainer();
        changes.setSpecialization(new TrainingType("Yoga"));
        when(profileManager.update(changes, dao, "Trainer")).thenReturn(changes);

        assertSame(changes, service.update(changes));
    }

    @Test
    void selectDelegatesToDao() {
        Trainer trainer = new Trainer();
        when(dao.findById(1L)).thenReturn(Optional.of(trainer));
        when(dao.findAll()).thenReturn(List.of(trainer));

        assertSame(trainer, service.findById(1L).orElseThrow());
        assertEquals(List.of(trainer), service.findAll());
    }
}
