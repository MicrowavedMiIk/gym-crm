package com.gymcrm.service;

import com.gymcrm.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UsernameGeneratorTest {

    @Mock
    private UserRepository users;
    private UsernameGenerator generator;

    @BeforeEach
    void setUp() {
        generator = new UsernameGenerator(users);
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
    void appendsFirstFreeSerialWhenTaken() {
        when(users.existsByUsernameIgnoreCase("Nino.Chikovani")).thenReturn(true);
        when(users.existsByUsernameIgnoreCase("Nino.Chikovani1")).thenReturn(true);

        assertEquals("Nino.Chikovani2", generator.generate("Nino", "Chikovani"));
    }
}
