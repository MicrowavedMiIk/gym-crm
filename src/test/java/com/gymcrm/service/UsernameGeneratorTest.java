package com.gymcrm.service;

import com.gymcrm.dao.UsernameLookup;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UsernameGeneratorTest {

    @Mock
    private UsernameLookup trainees;
    @Mock
    private UsernameLookup trainers;
    private UsernameGenerator generator;

    @BeforeEach
    void setUp() {
        generator = new UsernameGenerator();
        generator.setLookups(List.of(trainees, trainers));
    }

    @Test
    void usesDotSeparatedNamesWhenFree() {
        assertEquals("Nino.Chikovani", generator.generate("Nino", "Chikovani"));
    }

    @Test
    void trimsInput() {
        assertEquals("Nino.Chikovani", generator.generate("  Nino ", " Chikovani  "));
    }

    @Test
    void appendsSerialWhenTaken() {
        when(trainees.existsByUsername("Nino.Chikovani")).thenReturn(true);
        assertEquals("Nino.Chikovani1", generator.generate("Nino", "Chikovani"));
    }

    @Test
    void skipsSerialsAlreadyTakenByTheOtherUserType() {
        when(trainees.existsByUsername("Nino.Chikovani")).thenReturn(true);
        when(trainers.existsByUsername("Nino.Chikovani1")).thenReturn(true);
        assertEquals("Nino.Chikovani2", generator.generate("Nino", "Chikovani"));
    }
}
