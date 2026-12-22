package com.gymcrm.api.controller;

import com.gymcrm.dto.Credentials;
import com.gymcrm.dto.TraineeSummary;
import com.gymcrm.dto.TrainerProfile;
import com.gymcrm.dto.TrainerTrainingCriteria;
import com.gymcrm.dto.TrainerUpdate;
import com.gymcrm.dto.TrainingInfo;
import com.gymcrm.exception.EntityNotFoundException;
import com.gymcrm.exception.StateConflictException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.LocalDate;
import java.util.List;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.startsWith;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class TrainerControllerTest extends ControllerTestSupport {

    private static final Credentials CREDENTIALS = new Credentials("Levan.Kapanadze", "pass1234");
    private static final String AUTH = basic("Levan.Kapanadze", "pass1234");
    private static final TrainerProfile PROFILE = new TrainerProfile("Levan.Kapanadze", "Levan", "Kapanadze",
            "Fitness", true, List.of(new TraineeSummary("Nino.Beridze", "Nino", "Beridze")));

    @BeforeEach
    void setUp() {
        init(new TrainerController(gym));
    }

    @Test
    void registerReturnsCreatedWithTheGeneratedCredentials() throws Exception {
        when(gym.createTrainer("Levan", "Kapanadze", "Fitness"))
                .thenReturn(new Credentials("Levan.Kapanadze", "abcDEF1234"));

        mvc.perform(post("/api/v1/trainers").contentType(APPLICATION_JSON)
                        .content("{\"firstName\":\"Levan\",\"lastName\":\"Kapanadze\",\"specialization\":\"Fitness\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.username", is("Levan.Kapanadze")))
                .andExpect(jsonPath("$.password", is("abcDEF1234")));
    }

    @Test
    void registerRequiresTheSpecialization() throws Exception {
        mvc.perform(post("/api/v1/trainers").contentType(APPLICATION_JSON)
                        .content("{\"firstName\":\"Levan\",\"lastName\":\"Kapanadze\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details[0]", startsWith("specialization")));
    }

    @Test
    void registerWithAnUnknownSpecializationIsNotFound() throws Exception {
        when(gym.createTrainer(any(), any(), any())).thenThrow(new EntityNotFoundException("Training type", "Chess"));

        mvc.perform(post("/api/v1/trainers").contentType(APPLICATION_JSON)
                        .content("{\"firstName\":\"A\",\"lastName\":\"B\",\"specialization\":\"Chess\"}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void getProfileReturnsTheProfileWithItsTrainees() throws Exception {
        when(gym.getTrainerByUsername(CREDENTIALS, "Levan.Kapanadze")).thenReturn(PROFILE);

        mvc.perform(get("/api/v1/trainers/Levan.Kapanadze").header("Authorization", AUTH))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.specialization", is("Fitness")))
                .andExpect(jsonPath("$.isActive", is(true)))
                .andExpect(jsonPath("$.trainees[0].username", is("Nino.Beridze")))
                .andExpect(jsonPath("$.trainees[0].lastName", is("Beridze")));
    }

    @Test
    void updateIgnoresTheSpecializationSentByTheClient() throws Exception {
        when(gym.updateTrainer(eq(CREDENTIALS), eq("Levan.Kapanadze"), any(TrainerUpdate.class))).thenReturn(PROFILE);

        mvc.perform(put("/api/v1/trainers/Levan.Kapanadze").header("Authorization", AUTH)
                        .contentType(APPLICATION_JSON).content("""
                                {"username":"Levan.Kapanadze","firstName":"Levan","lastName":"Gelashvili","specialization":"Yoga","isActive":true}"""))
                .andExpect(status().isOk());

        ArgumentCaptor<TrainerUpdate> update = ArgumentCaptor.forClass(TrainerUpdate.class);
        verify(gym).updateTrainer(eq(CREDENTIALS), eq("Levan.Kapanadze"), update.capture());
        assertEquals("Levan.Kapanadze", update.getValue().username());
        assertEquals("Gelashvili", update.getValue().lastName());
        assertEquals(true, update.getValue().active());
    }

    @Test
    void updateRequiresUsernameNamesAndIsActive() throws Exception {
        mvc.perform(put("/api/v1/trainers/Levan.Kapanadze").header("Authorization", AUTH)
                        .contentType(APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details", hasSize(4)));
    }

    @Test
    void trainingsAreFilteredByTheQueryParameters() throws Exception {
        when(gym.getTrainerTrainings(eq(CREDENTIALS), eq("Levan.Kapanadze"), any(TrainerTrainingCriteria.class)))
                .thenReturn(List.of(new TrainingInfo("Run", LocalDate.of(2026, 2, 1), "Fitness", 45,
                        "Nino Beridze", "Levan Kapanadze")));

        mvc.perform(get("/api/v1/trainers/Levan.Kapanadze/trainings").header("Authorization", AUTH)
                        .param("periodFrom", "2026-01-01").param("periodTo", "2026-12-31")
                        .param("traineeName", "Nino Beridze"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].trainingName", is("Run")))
                .andExpect(jsonPath("$[0].trainingDuration", is(45)))
                .andExpect(jsonPath("$[0].traineeName", is("Nino Beridze")));

        ArgumentCaptor<TrainerTrainingCriteria> criteria = ArgumentCaptor.forClass(TrainerTrainingCriteria.class);
        verify(gym).getTrainerTrainings(eq(CREDENTIALS), eq("Levan.Kapanadze"), criteria.capture());
        assertEquals("Nino Beridze", criteria.getValue().traineeName());
        assertEquals(LocalDate.of(2026, 12, 31), criteria.getValue().to());
    }

    @Test
    void activationIsPassedToTheFacade() throws Exception {
        mvc.perform(patch("/api/v1/trainers/Levan.Kapanadze/activation").header("Authorization", AUTH)
                        .contentType(APPLICATION_JSON).content("{\"isActive\":true}"))
                .andExpect(status().isOk());

        verify(gym).setTrainerActive(CREDENTIALS, "Levan.Kapanadze", true);
    }

    @Test
    void activationToTheCurrentStateIsAConflict() throws Exception {
        doThrow(new StateConflictException("already inactive"))
                .when(gym).setTrainerActive(any(), any(), anyBoolean());

        mvc.perform(patch("/api/v1/trainers/Levan.Kapanadze/activation").header("Authorization", AUTH)
                        .contentType(APPLICATION_JSON).content("{\"isActive\":false}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status", is(409)));
    }
}
