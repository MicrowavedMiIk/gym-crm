package com.gymcrm.api.controller;

import com.gymcrm.dto.Credentials;
import com.gymcrm.dto.TraineeProfile;
import com.gymcrm.dto.TraineeTrainingCriteria;
import com.gymcrm.dto.TraineeUpdate;
import com.gymcrm.dto.TrainerSummary;
import com.gymcrm.dto.TrainingInfo;
import com.gymcrm.exception.AccessDeniedException;
import com.gymcrm.exception.AuthenticationException;
import com.gymcrm.exception.EntityNotFoundException;
import com.gymcrm.exception.StateConflictException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.startsWith;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class TraineeControllerTest extends ControllerTestSupport {

    private static final Credentials CREDENTIALS = new Credentials("Nino.Beridze", "pass1234");
    private static final String AUTH = basic("Nino.Beridze", "pass1234");
    private static final TrainerSummary TRAINER =
            new TrainerSummary("Levan.Kapanadze", "Levan", "Kapanadze", "Fitness");
    private static final TraineeProfile PROFILE = new TraineeProfile("Nino.Beridze", "Nino", "Beridze",
            LocalDate.of(1995, 4, 12), "Tbilisi", true, List.of(TRAINER));

    @BeforeEach
    void setUp() {
        init(new TraineeController(gym));
    }

    @Test
    void registerReturnsCreatedWithTheGeneratedCredentials() throws Exception {
        when(gym.createTrainee("Nino", "Beridze", LocalDate.of(1995, 4, 12), "Tbilisi"))
                .thenReturn(new Credentials("Nino.Beridze", "abcDEF1234"));

        mvc.perform(post("/api/v1/trainees").contentType(APPLICATION_JSON).content("""
                        {"firstName":"Nino","lastName":"Beridze","dateOfBirth":"1995-04-12","address":"Tbilisi"}"""))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.username", is("Nino.Beridze")))
                .andExpect(jsonPath("$.password", is("abcDEF1234")))
                .andExpect(header().string("X-Transaction-Id", notNullValue()));
    }

    @Test
    void registerWithOnlyTheRequiredFieldsIsAccepted() throws Exception {
        when(gym.createTrainee("Nino", "Beridze", null, null)).thenReturn(new Credentials("Nino.Beridze", "pw"));

        mvc.perform(post("/api/v1/trainees").contentType(APPLICATION_JSON)
                        .content("{\"firstName\":\"Nino\",\"lastName\":\"Beridze\"}"))
                .andExpect(status().isCreated());
    }

    @Test
    void registerRejectsMissingNamesAndAFutureBirthDate() throws Exception {
        mvc.perform(post("/api/v1/trainees").contentType(APPLICATION_JSON)
                        .content("{\"firstName\":\"Nino\",\"dateOfBirth\":\"2999-01-01\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status", is(400)))
                .andExpect(jsonPath("$.message", is("Validation failed")))
                .andExpect(jsonPath("$.details", hasSize(2)))
                .andExpect(jsonPath("$.details[0]", startsWith("dateOfBirth")))
                .andExpect(jsonPath("$.details[1]", startsWith("lastName")))
                .andExpect(jsonPath("$.transactionId", notNullValue()));
        verifyNoInteractions(gym);
    }

    @Test
    void registerRejectsAnUnreadableBody() throws Exception {
        mvc.perform(post("/api/v1/trainees").contentType(APPLICATION_JSON).content("{not json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", is("Malformed or unreadable request body")));
    }

    @Test
    void getProfileReturnsTheProfileWithItsTrainers() throws Exception {
        when(gym.getTraineeByUsername(CREDENTIALS, "Nino.Beridze")).thenReturn(PROFILE);

        mvc.perform(get("/api/v1/trainees/Nino.Beridze").header("Authorization", AUTH))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.firstName", is("Nino")))
                .andExpect(jsonPath("$.lastName", is("Beridze")))
                .andExpect(jsonPath("$.dateOfBirth", is("1995-04-12")))
                .andExpect(jsonPath("$.address", is("Tbilisi")))
                .andExpect(jsonPath("$.isActive", is(true)))
                .andExpect(jsonPath("$.trainers[0].username", is("Levan.Kapanadze")))
                .andExpect(jsonPath("$.trainers[0].specialization", is("Fitness")));
    }

    @Test
    void anyCallWithoutCredentialsIsUnauthorized() throws Exception {
        mvc.perform(get("/api/v1/trainees/Nino.Beridze"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("WWW-Authenticate", "Basic realm=\"gym-crm\""))
                .andExpect(jsonPath("$.status", is(401)));
        verifyNoInteractions(gym);
    }

    @Test
    void malformedAuthorizationHeadersAreUnauthorized() throws Exception {
        mvc.perform(get("/api/v1/trainees/Nino.Beridze").header("Authorization", "Basic !!!"))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/trainees/Nino.Beridze")
                        .header("Authorization", "Basic bm9jb2xvbg=="))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/trainees/Nino.Beridze").header("Authorization", "Bearer abc"))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(gym);
    }

    @Test
    void wrongCredentialsAreUnauthorized() throws Exception {
        when(gym.getTraineeByUsername(any(), any())).thenThrow(new AuthenticationException("Invalid username or password"));

        mvc.perform(get("/api/v1/trainees/Nino.Beridze").header("Authorization", AUTH))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message", is("Invalid username or password")));
    }

    @Test
    void unknownTraineeIsNotFound() throws Exception {
        when(gym.getTraineeByUsername(any(), any())).thenThrow(new EntityNotFoundException("Trainee", "Ghost"));

        mvc.perform(get("/api/v1/trainees/Ghost").header("Authorization", AUTH))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message", containsString("Ghost")));
    }

    @Test
    void unexpectedFailuresDoNotLeakDetails() throws Exception {
        when(gym.getTraineeByUsername(any(), any())).thenThrow(new IllegalStateException("secret internals"));

        mvc.perform(get("/api/v1/trainees/Nino.Beridze").header("Authorization", AUTH))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.message", is("An unexpected error occurred")));
    }

    @Test
    void updateProfilePassesEveryFieldToTheFacade() throws Exception {
        when(gym.updateTrainee(eq(CREDENTIALS), eq("Nino.Beridze"), any(TraineeUpdate.class))).thenReturn(PROFILE);

        mvc.perform(put("/api/v1/trainees/Nino.Beridze").header("Authorization", AUTH)
                        .contentType(APPLICATION_JSON).content("""
                                {"username":"Nino.Beridze","firstName":"Nino","lastName":"Beridze",
                                 "dateOfBirth":"1995-04-12","address":"Batumi","isActive":false}"""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username", is("Nino.Beridze")));

        ArgumentCaptor<TraineeUpdate> update = ArgumentCaptor.forClass(TraineeUpdate.class);
        verify(gym).updateTrainee(eq(CREDENTIALS), eq("Nino.Beridze"), update.capture());
        assertEquals("Nino.Beridze", update.getValue().username());
        assertEquals("Batumi", update.getValue().address());
        assertEquals(false, update.getValue().active());
        assertEquals(LocalDate.of(1995, 4, 12), update.getValue().dateOfBirth());
    }

    @Test
    void updateProfileRequiresTheIsActiveField() throws Exception {
        mvc.perform(put("/api/v1/trainees/Nino.Beridze").header("Authorization", AUTH)
                        .contentType(APPLICATION_JSON)
                        .content("{\"username\":\"Nino.Beridze\",\"firstName\":\"Nino\",\"lastName\":\"Beridze\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details[0]", startsWith("isActive")));
        verify(gym, never()).updateTrainee(any(), any(), any());
    }

    @Test
    void deleteReturnsOk() throws Exception {
        mvc.perform(delete("/api/v1/trainees/Nino.Beridze").header("Authorization", AUTH))
                .andExpect(status().isOk());

        verify(gym).deleteTrainee(CREDENTIALS, "Nino.Beridze");
    }

    @Test
    void unassignedTrainersAreListed() throws Exception {
        when(gym.getUnassignedTrainers(CREDENTIALS, "Nino.Beridze")).thenReturn(List.of(TRAINER));

        mvc.perform(get("/api/v1/trainees/Nino.Beridze/unassigned-trainers").header("Authorization", AUTH))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].username", is("Levan.Kapanadze")))
                .andExpect(jsonPath("$[0].firstName", is("Levan")));
    }

    @Test
    @SuppressWarnings("unchecked")
    void trainersAreReplacedWithTheGivenUsernames() throws Exception {
        when(gym.updateTraineeTrainers(eq(CREDENTIALS), eq("Nino.Beridze"), any(Collection.class)))
                .thenReturn(List.of(TRAINER));

        mvc.perform(put("/api/v1/trainees/Nino.Beridze/trainers").header("Authorization", AUTH)
                        .contentType(APPLICATION_JSON)
                        .content("{\"trainers\":[{\"username\":\"Levan.Kapanadze\"}]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.trainers", hasSize(1)))
                .andExpect(jsonPath("$.trainers[0].specialization", is("Fitness")));

        verify(gym).updateTraineeTrainers(eq(CREDENTIALS), eq("Nino.Beridze"), eq(List.of("Levan.Kapanadze")));
    }

    @Test
    void trainersListIsRequiredAndItsEntriesMustHaveUsernames() throws Exception {
        mvc.perform(put("/api/v1/trainees/Nino.Beridze/trainers").header("Authorization", AUTH)
                        .contentType(APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details[0]", startsWith("trainers")));
        mvc.perform(put("/api/v1/trainees/Nino.Beridze/trainers").header("Authorization", AUTH)
                        .contentType(APPLICATION_JSON).content("{\"trainers\":[{\"username\":\" \"}]}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void trainingsAreFilteredByTheQueryParameters() throws Exception {
        when(gym.getTraineeTrainings(eq(CREDENTIALS), eq("Nino.Beridze"), any(TraineeTrainingCriteria.class)))
                .thenReturn(List.of(new TrainingInfo("Run", LocalDate.of(2026, 2, 1), "Fitness", 45,
                        "Nino Beridze", "Levan Kapanadze")));

        mvc.perform(get("/api/v1/trainees/Nino.Beridze/trainings").header("Authorization", AUTH)
                        .param("periodFrom", "2026-01-01").param("periodTo", "2026-12-31")
                        .param("trainerName", "Levan Kapanadze").param("trainingType", "Fitness"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].trainingName", is("Run")))
                .andExpect(jsonPath("$[0].trainingDate", is("2026-02-01")))
                .andExpect(jsonPath("$[0].trainingType", is("Fitness")))
                .andExpect(jsonPath("$[0].trainingDuration", is(45)))
                .andExpect(jsonPath("$[0].trainerName", is("Levan Kapanadze")));

        ArgumentCaptor<TraineeTrainingCriteria> criteria = ArgumentCaptor.forClass(TraineeTrainingCriteria.class);
        verify(gym).getTraineeTrainings(eq(CREDENTIALS), eq("Nino.Beridze"), criteria.capture());
        assertEquals(LocalDate.of(2026, 1, 1), criteria.getValue().from());
        assertEquals(LocalDate.of(2026, 12, 31), criteria.getValue().to());
        assertEquals("Levan Kapanadze", criteria.getValue().trainerName());
        assertEquals("Fitness", criteria.getValue().trainingType());
    }

    @Test
    void trainingFiltersAreOptional() throws Exception {
        when(gym.getTraineeTrainings(eq(CREDENTIALS), eq("Nino.Beridze"), any())).thenReturn(List.of());

        mvc.perform(get("/api/v1/trainees/Nino.Beridze/trainings").header("Authorization", AUTH))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        ArgumentCaptor<TraineeTrainingCriteria> criteria = ArgumentCaptor.forClass(TraineeTrainingCriteria.class);
        verify(gym).getTraineeTrainings(eq(CREDENTIALS), eq("Nino.Beridze"), criteria.capture());
        assertNull(criteria.getValue().from());
        assertNull(criteria.getValue().trainerName());
    }

    @Test
    void anInvalidDateParameterIsABadRequest() throws Exception {
        mvc.perform(get("/api/v1/trainees/Nino.Beridze/trainings").header("Authorization", AUTH)
                        .param("periodFrom", "yesterday"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", is("Invalid value for parameter 'periodFrom'")));
    }

    @Test
    void activationIsPassedToTheFacade() throws Exception {
        mvc.perform(patch("/api/v1/trainees/Nino.Beridze/activation").header("Authorization", AUTH)
                        .contentType(APPLICATION_JSON).content("{\"isActive\":false}"))
                .andExpect(status().isOk());

        verify(gym).setTraineeActive(CREDENTIALS, "Nino.Beridze", false);
    }

    @Test
    void activationToTheCurrentStateIsAConflict() throws Exception {
        org.mockito.Mockito.doThrow(new StateConflictException("already active"))
                .when(gym).setTraineeActive(any(), any(), anyBoolean());

        mvc.perform(patch("/api/v1/trainees/Nino.Beridze/activation").header("Authorization", AUTH)
                        .contentType(APPLICATION_JSON).content("{\"isActive\":true}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", is("already active")));
    }

    @Test
    void activationRequiresTheIsActiveField() throws Exception {
        mvc.perform(patch("/api/v1/trainees/Nino.Beridze/activation").header("Authorization", AUTH)
                        .contentType(APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void unsupportedMethodsAreRejectedWithAllowedOnes() throws Exception {
        mvc.perform(post("/api/v1/trainees/Nino.Beridze").header("Authorization", AUTH))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(header().exists("Allow"))
                .andExpect(jsonPath("$.status", is(405)));
    }

    @Test
    void aForbiddenUpdateIsReportedAsForbidden() throws Exception {
        when(gym.updateTrainee(any(), any(), any())).thenThrow(new AccessDeniedException("Not yours"));

        mvc.perform(put("/api/v1/trainees/Someone.Else").header("Authorization", AUTH)
                        .contentType(APPLICATION_JSON).content("""
                                {"username":"Someone.Else","firstName":"A","lastName":"B","isActive":true}"""))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status", is(403)));
    }

    @Test
    void overlongTextIsRejectedAsBadRequest() throws Exception {
        String tooLong = "a".repeat(256);

        mvc.perform(post("/api/v1/trainees").contentType(APPLICATION_JSON).content("""
                        {"firstName":"%s","lastName":"%s","address":"%s"}""".formatted(tooLong, tooLong, tooLong)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details", hasSize(3)));
        verifyNoInteractions(gym);
    }

    @Test
    void aClientSuppliedTransactionIdIsIgnored() throws Exception {
        mvc.perform(get("/api/v1/trainees/Nino.Beridze").header("X-Transaction-Id", "abc-123"))
                .andExpect(header().string("X-Transaction-Id", not("abc-123")));
    }
}
