package com.gymcrm.service;

import com.gymcrm.dao.TraineeDao;
import com.gymcrm.exception.EntityNotFoundException;
import com.gymcrm.model.Trainee;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.never;

@ExtendWith(MockitoExtension.class)
class TraineeServiceTest {

    @Mock
    private TraineeDao dao;
    @Mock
    private ProfileManager profileManager;
    @InjectMocks
    private TraineeService service;

    @Test
    void createBuildsProfileAndRegistersIt() {
        LocalDate birth = LocalDate.of(1990, 1, 1);

        Trainee created = service.create("Giorgi", "Beridze", birth, "Addr");

        assertEquals("Giorgi", created.getFirstName());
        assertEquals("Beridze", created.getLastName());
        assertEquals(birth, created.getDateOfBirth());
        assertEquals("Addr", created.getAddress());
        verify(profileManager).register(created, dao);
    }

    @Test
    void deleteRemovesExisting() {
        service.delete(1L);

        verify(profileManager).getExisting(1L, dao, "Trainee");
        verify(dao).deleteById(1L);
    }

    @Test
    void deleteUnknownDoesNotReachTheDao() {
        when(profileManager.getExisting(1L, dao, "Trainee"))
                .thenThrow(new EntityNotFoundException("Trainee", 1L));

        assertThrows(EntityNotFoundException.class, () -> service.delete(1L));
        verify(dao, never()).deleteById(1L);
    }

    @Test
    void updateDelegatesToProfileManager() {
        Trainee changes = new Trainee();
        when(profileManager.update(changes, dao, "Trainee")).thenReturn(changes);

        assertSame(changes, service.update(changes));
    }

    @Test
    void selectDelegatesToDao() {
        Trainee trainee = new Trainee();
        when(dao.findById(1L)).thenReturn(Optional.of(trainee));
        when(dao.findAll()).thenReturn(List.of(trainee));

        assertSame(trainee, service.findById(1L).orElseThrow());
        assertEquals(List.of(trainee), service.findAll());
    }
}
