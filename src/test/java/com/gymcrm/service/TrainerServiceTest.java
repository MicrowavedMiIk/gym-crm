package com.gymcrm.service;

import com.gymcrm.dao.TrainerDao;
import com.gymcrm.exception.EntityNotFoundException;
import com.gymcrm.model.Trainer;
import com.gymcrm.model.TrainingType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TrainerServiceTest {

    @Mock
    private TrainerDao dao;
    @Mock
    private UsernameGenerator usernameGenerator;
    @Mock
    private PasswordGenerator passwordGenerator;
    private TrainerService service;

    @BeforeEach
    void setUp() {
        service = new TrainerService();
        service.setTrainerDao(dao);
        service.setUsernameGenerator(usernameGenerator);
        service.setPasswordGenerator(passwordGenerator);
    }

    @Test
    void createGeneratesCredentials() {
        when(passwordGenerator.generate()).thenReturn("1234567890");
        when(usernameGenerator.generate("Levan", "Kapanadze")).thenReturn("Levan.Kapanadze");
        when(dao.save(any(Trainer.class))).thenAnswer(i -> i.getArgument(0));

        Trainer created = service.create("Levan", "Kapanadze", new TrainingType("Strength"));

        assertEquals("Levan.Kapanadze", created.getUsername());
        assertEquals("1234567890", created.getPassword());
        assertEquals(new TrainingType("strength"), created.getSpecialization());
    }

    @Test
    void createValidatesInput() {
        assertThrows(IllegalArgumentException.class, () -> service.create("", "Kapanadze", new TrainingType("x")));
        assertThrows(IllegalArgumentException.class, () -> service.create("Levan", "Kapanadze", null));
    }

    @Test
    void updateKeepsCredentials() {
        Trainer existing = new Trainer();
        existing.setUserId(1L);
        existing.setUsername("Levan.Kapanadze");
        existing.setPassword("pw");
        when(dao.findById(1L)).thenReturn(Optional.of(existing));
        when(dao.save(any(Trainer.class))).thenAnswer(i -> i.getArgument(0));

        Trainer changes = new Trainer();
        changes.setUserId(1L);
        changes.setFirstName("Levan");
        changes.setLastName("Kapanadze");
        changes.setSpecialization(new TrainingType("Yoga"));
        Trainer saved = service.update(changes);

        assertEquals("Levan.Kapanadze", saved.getUsername());
        assertEquals("pw", saved.getPassword());
    }

    @Test
    void updateUnknownFails() {
        when(dao.findById(5L)).thenReturn(Optional.empty());
        Trainer missing = new Trainer();
        missing.setUserId(5L);
        missing.setFirstName("A");
        missing.setLastName("B");
        missing.setSpecialization(new TrainingType("Yoga"));

        assertThrows(EntityNotFoundException.class, () -> service.update(missing));
    }

    @Test
    void selectDelegates() {
        Trainer trainer = new Trainer();
        when(dao.findById(1L)).thenReturn(Optional.of(trainer));
        when(dao.findAll()).thenReturn(List.of(trainer));

        assertSame(trainer, service.findById(1L).orElseThrow());
        assertEquals(1, service.findAll().size());
    }
}
