package com.gymcrm.service;

import com.gymcrm.dao.TraineeDao;
import com.gymcrm.exception.EntityNotFoundException;
import com.gymcrm.model.Trainee;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TraineeServiceTest {

    @Mock
    private TraineeDao dao;
    @Mock
    private UsernameGenerator usernameGenerator;
    @Mock
    private PasswordGenerator passwordGenerator;
    private TraineeService service;

    @BeforeEach
    void setUp() {
        service = new TraineeService();
        service.setTraineeDao(dao);
        service.setUsernameGenerator(usernameGenerator);
        service.setPasswordGenerator(passwordGenerator);
    }

    @Test
    void createGeneratesCredentialsAndSaves() {
        when(passwordGenerator.generate()).thenReturn("abcdefghij");
        when(usernameGenerator.generate("Giorgi", "Beridze")).thenReturn("Giorgi.Beridze");
        when(dao.save(any(Trainee.class))).thenAnswer(i -> i.getArgument(0));

        Trainee created = service.create(" Giorgi ", "Beridze", LocalDate.of(1990, 1, 1), "Addr");

        assertEquals("Giorgi.Beridze", created.getUsername());
        assertEquals("abcdefghij", created.getPassword());
        assertEquals("Giorgi", created.getFirstName());
        assertTrue(created.isActive());
    }

    @Test
    void createRejectsBlankNames() {
        assertThrows(IllegalArgumentException.class, () -> service.create(" ", "Beridze", null, null));
        assertThrows(IllegalArgumentException.class, () -> service.create("Giorgi", null, null, null));
    }

    @Test
    void updateKeepsUsernameAndPassword() {
        Trainee existing = trainee(1L, "Giorgi.Beridze", "secret");
        when(dao.findById(1L)).thenReturn(Optional.of(existing));
        when(dao.save(any(Trainee.class))).thenAnswer(i -> i.getArgument(0));

        Trainee changes = trainee(1L, "hacked", "hacked");
        changes.setFirstName("Giorgi");
        changes.setLastName("Beridze");
        changes.setAddress("New");
        Trainee saved = service.update(changes);

        assertEquals("Giorgi.Beridze", saved.getUsername());
        assertEquals("secret", saved.getPassword());
        assertEquals("New", saved.getAddress());
    }

    @Test
    void updateUnknownTraineeFails() {
        when(dao.findById(9L)).thenReturn(Optional.empty());
        Trainee missing = trainee(9L, "x", "y");
        missing.setFirstName("A");
        missing.setLastName("B");

        assertThrows(EntityNotFoundException.class, () -> service.update(missing));
    }

    @Test
    void updateRejectsNullProfileAndNullId() {
        assertThrows(IllegalArgumentException.class, () -> service.update(null));
        assertThrows(IllegalArgumentException.class, () -> service.update(trainee(null, "x", "y")));
    }

    @Test
    void updateRejectsBlankNamesAndSavesNothing() {
        Trainee changes = trainee(1L, "x", "y");
        changes.setFirstName(" ");
        changes.setLastName("Beridze");

        assertThrows(IllegalArgumentException.class, () -> service.update(changes));
        verify(dao, never()).save(any());
    }

    @Test
    void deleteRemovesExisting() {
        when(dao.findById(1L)).thenReturn(Optional.of(trainee(1L, "a", "b")));
        service.delete(1L);
        verify(dao).deleteById(1L);
    }

    @Test
    void deleteUnknownFails() {
        when(dao.findById(1L)).thenReturn(Optional.empty());
        assertThrows(EntityNotFoundException.class, () -> service.delete(1L));
    }

    @Test
    void selectDelegatesToDao() {
        Trainee trainee = trainee(1L, "a", "b");
        when(dao.findById(1L)).thenReturn(Optional.of(trainee));
        when(dao.findAll()).thenReturn(List.of(trainee));

        assertEquals(Optional.of(trainee), service.findById(1L));
        assertEquals(List.of(trainee), service.findAll());
    }

    private static Trainee trainee(Long id, String username, String password) {
        Trainee trainee = new Trainee();
        trainee.setUserId(id);
        trainee.setUsername(username);
        trainee.setPassword(password);
        return trainee;
    }
}
