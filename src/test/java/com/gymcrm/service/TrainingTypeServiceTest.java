package com.gymcrm.service;

import com.gymcrm.TestData;
import com.gymcrm.dto.Credentials;
import com.gymcrm.dto.TrainingTypeInfo;
import com.gymcrm.exception.AuthenticationException;
import com.gymcrm.repository.TrainingTypeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TrainingTypeServiceTest {

    private static final Credentials CREDENTIALS = new Credentials("Nino.Beridze", "pass");

    @Mock
    private TrainingTypeRepository trainingTypes;
    @Mock
    private AuthenticationService authentication;

    private TrainingTypeService service;

    @BeforeEach
    void setUp() {
        service = new TrainingTypeService(trainingTypes, authentication);
    }

    @Test
    void findAllReturnsEveryTypeForAnAuthenticatedUser() {
        when(trainingTypes.findAll()).thenReturn(
                List.of(TestData.trainingType("Fitness"), TestData.trainingType("Yoga")));

        List<TrainingTypeInfo> found = service.findAll(CREDENTIALS);

        assertEquals(List.of("Fitness", "Yoga"), found.stream().map(TrainingTypeInfo::name).toList());
    }

    @Test
    void findAllRequiresAuthentication() {
        when(authentication.authenticate(CREDENTIALS)).thenThrow(new AuthenticationException("no"));

        assertThrows(AuthenticationException.class, () -> service.findAll(CREDENTIALS));
        verifyNoInteractions(trainingTypes);
    }
}
