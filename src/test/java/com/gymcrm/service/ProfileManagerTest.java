package com.gymcrm.service;

import com.gymcrm.dao.ProfileDao;
import com.gymcrm.exception.EntityNotFoundException;
import com.gymcrm.model.Trainee;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProfileManagerTest {

    @Mock
    private UsernameGenerator usernameGenerator;
    @Mock
    private PasswordGenerator passwordGenerator;
    @Mock
    private ProfileDao<Trainee> dao;
    @InjectMocks
    private ProfileManager manager;

    @Test
    void registerTrimsNamesGeneratesCredentialsAndSaves() {
        when(passwordGenerator.generate()).thenReturn("abcdefghij");
        when(usernameGenerator.generate("Giorgi", "Beridze")).thenReturn("Giorgi.Beridze");

        Trainee created = manager.register(trainee(null, " Giorgi ", "Beridze "), dao);

        assertEquals("Giorgi", created.getFirstName());
        assertEquals("Beridze", created.getLastName());
        assertEquals("Giorgi.Beridze", created.getUsername());
        assertEquals("abcdefghij", created.getPassword());
        assertTrue(created.isActive());
        verify(dao).save(created);
    }

    @Test
    void registerRejectsBlankNames() {
        assertThrows(IllegalArgumentException.class, () -> manager.register(trainee(null, " ", "B"), dao));
        assertThrows(IllegalArgumentException.class, () -> manager.register(trainee(null, "A", null), dao));
        verifyNoInteractions(dao);
    }

    @Test
    void updateKeepsStoredCredentials() {
        Trainee existing = trainee(1L, "A", "B");
        existing.setUsername("A.B");
        existing.setPassword("secret");
        Trainee changes = trainee(1L, " C ", "D");
        changes.setUsername("hacked");
        changes.setPassword("hacked");
        when(dao.findById(1L)).thenReturn(Optional.of(existing));
        when(dao.save(changes)).thenReturn(changes);

        Trainee saved = manager.update(changes, dao, "Trainee");

        assertEquals("C", saved.getFirstName());
        assertEquals("A.B", saved.getUsername());
        assertEquals("secret", saved.getPassword());
    }

    @Test
    void updateRejectsInvalidProfilesWithoutTouchingTheDao() {
        assertThrows(IllegalArgumentException.class, () -> manager.update(null, dao, "Trainee"));
        assertThrows(IllegalArgumentException.class, () -> manager.update(trainee(null, "A", "B"), dao, "Trainee"));
        assertThrows(IllegalArgumentException.class, () -> manager.update(trainee(1L, " ", "B"), dao, "Trainee"));
        assertThrows(IllegalArgumentException.class, () -> manager.update(trainee(1L, "A", ""), dao, "Trainee"));
        verifyNoInteractions(dao);
    }

    @Test
    void getExistingFailsForUnknownId() {
        when(dao.findById(9L)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class, () -> manager.getExisting(9L, dao, "Trainee"));
    }

    private static Trainee trainee(Long id, String firstName, String lastName) {
        Trainee trainee = new Trainee();
        trainee.setUserId(id);
        trainee.setFirstName(firstName);
        trainee.setLastName(lastName);
        return trainee;
    }
}
