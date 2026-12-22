package com.gymcrm.api.controller;

import com.gymcrm.dto.Credentials;
import com.gymcrm.dto.NewTraining;
import com.gymcrm.dto.TrainingTypeInfo;
import com.gymcrm.exception.AccessDeniedException;
import com.gymcrm.exception.AuthenticationException;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;

import java.time.LocalDate;
import java.util.List;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.startsWith;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class OtherControllersTest extends ControllerTestSupport {

    private static final Credentials CREDENTIALS = new Credentials("Nino.Beridze", "pass1234");
    private static final String AUTH = basic("Nino.Beridze", "pass1234");

    @Test
    void loginAcceptsValidCredentials() throws Exception {
        init(new AuthController(gym));

        mvc.perform(get("/api/v1/auth/login").header("Authorization", AUTH))
                .andExpect(status().isOk());

        verify(gym).login(CREDENTIALS);
    }

    @Test
    void loginRejectsWrongCredentials() throws Exception {
        init(new AuthController(gym));
        Mockito.doThrow(new AuthenticationException("Invalid username or password")).when(gym).login(any());

        mvc.perform(get("/api/v1/auth/login").header("Authorization", AUTH))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void loginWithoutHeaderIsUnauthorized() throws Exception {
        init(new AuthController(gym));

        mvc.perform(get("/api/v1/auth/login")).andExpect(status().isUnauthorized());
        verifyNoInteractions(gym);
    }

    @Test
    void changePasswordUsesTheOldPasswordAsAuthentication() throws Exception {
        init(new AuthController(gym));

        mvc.perform(put("/api/v1/auth/password").contentType(APPLICATION_JSON).content("""
                        {"username":"Nino.Beridze","oldPassword":"pass1234","newPassword":"brandNew123"}"""))
                .andExpect(status().isOk());

        verify(gym).changePassword(CREDENTIALS, "brandNew123");
    }

    @Test
    void changePasswordValidatesTheBody() throws Exception {
        init(new AuthController(gym));

        mvc.perform(put("/api/v1/auth/password").contentType(APPLICATION_JSON).content("""
                        {"username":"Nino.Beridze","oldPassword":"pass1234","newPassword":"short"}"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details[0]", startsWith("newPassword")));
        mvc.perform(put("/api/v1/auth/password").contentType(APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details", hasSize(3)));
        verifyNoInteractions(gym);
    }

    @Test
    void changePasswordWithAWrongOldPasswordIsUnauthorized() throws Exception {
        init(new AuthController(gym));
        Mockito.doThrow(new AuthenticationException("Invalid username or password"))
                .when(gym).changePassword(any(), any());

        mvc.perform(put("/api/v1/auth/password").contentType(APPLICATION_JSON).content("""
                        {"username":"Nino.Beridze","oldPassword":"wrong","newPassword":"brandNew123"}"""))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void addTrainingPassesEveryFieldToTheFacade() throws Exception {
        init(new TrainingController(gym));

        mvc.perform(post("/api/v1/trainings").header("Authorization", AUTH).contentType(APPLICATION_JSON)
                        .content("""
                                {"traineeUsername":"Nino.Beridze","trainerUsername":"Levan.Kapanadze",
                                 "trainingName":"Morning run","trainingDate":"2026-02-01","trainingDuration":45}"""))
                .andExpect(status().isOk());

        ArgumentCaptor<NewTraining> training = ArgumentCaptor.forClass(NewTraining.class);
        verify(gym).addTraining(eq(CREDENTIALS), training.capture());
        assertEquals("Levan.Kapanadze", training.getValue().trainerUsername());
        assertEquals("Morning run", training.getValue().name());
        assertEquals(LocalDate.of(2026, 2, 1), training.getValue().date());
        assertEquals(45, training.getValue().durationMinutes());
    }

    @Test
    void addTrainingValidatesEveryField() throws Exception {
        init(new TrainingController(gym));

        mvc.perform(post("/api/v1/trainings").header("Authorization", AUTH).contentType(APPLICATION_JSON)
                        .content("{\"trainingDuration\":0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details", hasSize(5)));
        verify(gym, Mockito.never()).addTraining(any(), any());
    }

    @Test
    void addTrainingForSomeoneElseIsForbidden() throws Exception {
        init(new TrainingController(gym));
        when(gym.addTraining(any(), any())).thenThrow(new AccessDeniedException("Only the trainee or the trainer"));

        mvc.perform(post("/api/v1/trainings").header("Authorization", AUTH).contentType(APPLICATION_JSON)
                        .content("""
                                {"traineeUsername":"A.B","trainerUsername":"C.D","trainingName":"Run",
                                 "trainingDate":"2026-02-01","trainingDuration":30}"""))
                .andExpect(status().isForbidden());
    }

    @Test
    void trainingTypesAreListedWithTheirIds() throws Exception {
        init(new TrainingTypeController(gym));
        when(gym.getTrainingTypes(CREDENTIALS))
                .thenReturn(List.of(new TrainingTypeInfo(1L, "Fitness"), new TrainingTypeInfo(2L, "Yoga")));

        mvc.perform(get("/api/v1/training-types").header("Authorization", AUTH))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[1].id", is(2)))
                .andExpect(jsonPath("$[1].name", is("Yoga")));
    }

    @Test
    void trainingTypesNeedCredentials() throws Exception {
        init(new TrainingTypeController(gym));

        mvc.perform(get("/api/v1/training-types")).andExpect(status().isUnauthorized());
    }
}
