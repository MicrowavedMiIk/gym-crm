package com.gymcrm.integration;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.startsWith;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class RestApiIntegrationTest extends IntegrationTestSupport {

    @Autowired
    private MockMvc mvc;

    private record Account(String username, String password) {

        String auth() {
            return basic(username, password);
        }
    }

    private static String basic(String username, String password) {
        return "Basic " + Base64.getEncoder().encodeToString((username + ":" + password).getBytes(StandardCharsets.UTF_8));
    }

    private Account register(String path, String body) throws Exception {
        String response = mvc.perform(post(path).contentType(APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return new Account(JsonPath.read(response, "$.username"), JsonPath.read(response, "$.password"));
    }

    private Account registerTrainee(String first, String last) throws Exception {
        return register("/api/v1/trainees", """
                {"firstName":"%s","lastName":"%s","dateOfBirth":"1995-04-12","address":"Tbilisi"}"""
                .formatted(first, last));
    }

    private Account registerTrainer(String first, String last, String specialization) throws Exception {
        return register("/api/v1/trainers", """
                {"firstName":"%s","lastName":"%s","specialization":"%s"}""".formatted(first, last, specialization));
    }

    private ResultActions addTraining(Account caller, Account trainee, Account trainer, String name, String date,
                                      int minutes) throws Exception {
        return mvc.perform(post("/api/v1/trainings").header("Authorization", caller.auth())
                .contentType(APPLICATION_JSON).content("""
                        {"traineeUsername":"%s","trainerUsername":"%s","trainingName":"%s",
                         "trainingDate":"%s","trainingDuration":%d}""".formatted(trainee.username(),
                        trainer.username(), name, date, minutes)));
    }

    @Test
    void registrationGeneratesUniqueUsernamesAndTenCharacterPasswords() throws Exception {
        Account first = registerTrainee("Nino", "Beridze");
        Account second = registerTrainee("Nino", "Beridze");
        Account trainer = registerTrainer("Nino", "Beridze", "Fitness");

        assertEquals("Nino.Beridze", first.username());
        assertEquals("Nino.Beridze1", second.username());
        assertEquals("Nino.Beridze2", trainer.username());
        assertEquals(10, first.password().length());
    }

    @Test
    void loginAndPasswordChangeWork() throws Exception {
        Account nino = registerTrainee("Nino", "Beridze");

        mvc.perform(get("/api/v1/auth/login").header("Authorization", nino.auth())).andExpect(status().isOk());
        mvc.perform(get("/api/v1/auth/login").header("Authorization", basic(nino.username(), "wrongPass1")))
                .andExpect(status().isUnauthorized());

        mvc.perform(put("/api/v1/auth/password").contentType(APPLICATION_JSON).content("""
                        {"username":"%s","oldPassword":"%s","newPassword":"brandNew123"}"""
                        .formatted(nino.username(), nino.password())))
                .andExpect(status().isOk());

        mvc.perform(get("/api/v1/auth/login").header("Authorization", nino.auth()))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/auth/login").header("Authorization", basic(nino.username(), "brandNew123")))
                .andExpect(status().isOk());
    }

    @Test
    void passwordChangeRejectsShortPasswordsAndWrongOldPasswords() throws Exception {
        Account nino = registerTrainee("Nino", "Beridze");

        mvc.perform(put("/api/v1/auth/password").contentType(APPLICATION_JSON).content("""
                        {"username":"%s","oldPassword":"%s","newPassword":"short"}"""
                        .formatted(nino.username(), nino.password())))
                .andExpect(status().isBadRequest());
        mvc.perform(put("/api/v1/auth/password").contentType(APPLICATION_JSON).content("""
                        {"username":"%s","oldPassword":"nope","newPassword":"brandNew123"}"""
                        .formatted(nino.username())))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void traineeAndTrainerJourney() throws Exception {
        Account nino = registerTrainee("Nino", "Beridze");
        Account levan = registerTrainer("Levan", "Kapanadze", "Fitness");

        mvc.perform(get("/api/v1/training-types").header("Authorization", nino.auth()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThan(0))))
                .andExpect(jsonPath("$[0].id", notNullValue()))
                .andExpect(jsonPath("$[0].name", notNullValue()));

        mvc.perform(get("/api/v1/trainees/" + nino.username() + "/unassigned-trainers")
                        .header("Authorization", nino.auth()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].username", is(levan.username())));

        mvc.perform(put("/api/v1/trainees/" + nino.username() + "/trainers")
                        .header("Authorization", nino.auth()).contentType(APPLICATION_JSON)
                        .content("{\"trainers\":[{\"username\":\"" + levan.username() + "\"}]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.trainers[0].specialization", is("Fitness")));

        mvc.perform(get("/api/v1/trainees/" + nino.username() + "/unassigned-trainers")
                        .header("Authorization", nino.auth()))
                .andExpect(jsonPath("$", hasSize(0)));

        mvc.perform(get("/api/v1/trainees/" + nino.username()).header("Authorization", nino.auth()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.firstName", is("Nino")))
                .andExpect(jsonPath("$.dateOfBirth", is("1995-04-12")))
                .andExpect(jsonPath("$.isActive", is(true)))
                .andExpect(jsonPath("$.trainers", hasSize(1)));

        mvc.perform(get("/api/v1/trainers/" + levan.username()).header("Authorization", levan.auth()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.specialization", is("Fitness")))
                .andExpect(jsonPath("$.trainees[0].username", is(nino.username())));

        addTraining(nino, nino, levan, "Morning run", "2026-02-01", 45).andExpect(status().isOk());
        addTraining(levan, nino, levan, "Evening stretch", "2026-03-01", 30).andExpect(status().isOk());

        mvc.perform(get("/api/v1/trainees/" + nino.username() + "/trainings").header("Authorization", nino.auth()))
                .andExpect(jsonPath("$", hasSize(2)));
        mvc.perform(get("/api/v1/trainees/" + nino.username() + "/trainings").header("Authorization", nino.auth())
                        .param("periodFrom", "2026-02-15").param("trainerName", "Levan Kapanadze")
                        .param("trainingType", "Fitness"))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].trainingName", is("Evening stretch")))
                .andExpect(jsonPath("$[0].trainerName", is("Levan Kapanadze")))
                .andExpect(jsonPath("$[0].trainingDuration", is(30)));
        mvc.perform(get("/api/v1/trainers/" + levan.username() + "/trainings").header("Authorization", levan.auth())
                        .param("traineeName", "Beridze Nino").param("periodTo", "2026-02-28"))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].trainingName", is("Morning run")))
                .andExpect(jsonPath("$[0].traineeName", is("Nino Beridze")));

        mvc.perform(delete("/api/v1/trainees/" + nino.username()).header("Authorization", nino.auth()))
                .andExpect(status().isOk());
        mvc.perform(get("/api/v1/auth/login").header("Authorization", nino.auth()))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/trainers/" + levan.username() + "/trainings").header("Authorization", levan.auth()))
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void profilesCanBeUpdatedButNotTheUsernameOrSpecialization() throws Exception {
        Account nino = registerTrainee("Nino", "Beridze");
        Account levan = registerTrainer("Levan", "Kapanadze", "Fitness");

        mvc.perform(put("/api/v1/trainees/" + nino.username()).header("Authorization", nino.auth())
                        .contentType(APPLICATION_JSON).content("""
                                {"username":"%s","firstName":"Ninoshka","lastName":"Beridze","address":"Batumi","isActive":true}""".formatted(nino.username())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username", is(nino.username())))
                .andExpect(jsonPath("$.firstName", is("Ninoshka")))
                .andExpect(jsonPath("$.address", is("Batumi")));

        mvc.perform(put("/api/v1/trainers/" + levan.username()).header("Authorization", levan.auth())
                        .contentType(APPLICATION_JSON).content("""
                                {"username":"%s","firstName":"Levan","lastName":"Gelashvili",
                                 "specialization":"Yoga","isActive":true}""".formatted(levan.username())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username", is(levan.username())))
                .andExpect(jsonPath("$.lastName", is("Gelashvili")))
                .andExpect(jsonPath("$.specialization", is("Fitness")));
    }

    @Test
    void activationIsNotIdempotentAndWorksForDeactivatedAccounts() throws Exception {
        Account nino = registerTrainee("Nino", "Beridze");
        String path = "/api/v1/trainees/" + nino.username() + "/activation";

        mvc.perform(patch(path).header("Authorization", nino.auth()).contentType(APPLICATION_JSON)
                        .content("{\"isActive\":true}"))
                .andExpect(status().isConflict());
        mvc.perform(patch(path).header("Authorization", nino.auth()).contentType(APPLICATION_JSON)
                        .content("{\"isActive\":false}"))
                .andExpect(status().isOk());
        mvc.perform(patch(path).header("Authorization", nino.auth()).contentType(APPLICATION_JSON)
                        .content("{\"isActive\":false}"))
                .andExpect(status().isConflict());
        mvc.perform(get("/api/v1/auth/login").header("Authorization", nino.auth()))
                .andExpect(status().isUnauthorized());
        mvc.perform(patch(path).header("Authorization", nino.auth()).contentType(APPLICATION_JSON)
                        .content("{\"isActive\":true}"))
                .andExpect(status().isOk());
        mvc.perform(get("/api/v1/auth/login").header("Authorization", nino.auth()))
                .andExpect(status().isOk());
    }

    @Test
    void deactivatedTrainersAreNotOfferedToTrainees() throws Exception {
        Account nino = registerTrainee("Nino", "Beridze");
        Account levan = registerTrainer("Levan", "Kapanadze", "Fitness");

        mvc.perform(patch("/api/v1/trainers/" + levan.username() + "/activation")
                        .header("Authorization", levan.auth()).contentType(APPLICATION_JSON)
                        .content("{\"isActive\":false}"))
                .andExpect(status().isOk());

        mvc.perform(get("/api/v1/trainees/" + nino.username() + "/unassigned-trainers")
                        .header("Authorization", nino.auth()))
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void validationAndLookupErrorsUseTheCommonErrorFormat() throws Exception {
        Account nino = registerTrainee("Nino", "Beridze");

        mvc.perform(post("/api/v1/trainees").contentType(APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status", is(400)))
                .andExpect(jsonPath("$.details", hasSize(2)))
                .andExpect(jsonPath("$.path", is("/api/v1/trainees")))
                .andExpect(jsonPath("$.transactionId", notNullValue()));
        mvc.perform(post("/api/v1/trainers").contentType(APPLICATION_JSON).content("""
                        {"firstName":"A","lastName":"B","specialization":"Chess"}"""))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/trainees/Ghost.User").header("Authorization", nino.auth()))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/v1/trainees").contentType(APPLICATION_JSON).content("{broken"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/v1/nothing-here").header("Authorization", nino.auth()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status", is(404)));
    }

    @Test
    void accessRulesAreEnforced() throws Exception {
        Account nino = registerTrainee("Nino", "Beridze");
        Account ana = registerTrainee("Ana", "Lomidze");
        Account levan = registerTrainer("Levan", "Kapanadze", "Fitness");

        mvc.perform(get("/api/v1/trainees/" + nino.username()))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("WWW-Authenticate", startsWith("Basic")));
        mvc.perform(get("/api/v1/trainers/" + levan.username()).header("Authorization", nino.auth()))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/trainees/" + nino.username()).header("Authorization", levan.auth()))
                .andExpect(status().isUnauthorized());
        mvc.perform(put("/api/v1/trainees/" + nino.username()).header("Authorization", ana.auth())
                        .contentType(APPLICATION_JSON).content("""
                                {"username":"%s","firstName":"X","lastName":"Y","isActive":true}"""
                                .formatted(nino.username())))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/api/v1/trainees/" + nino.username()).header("Authorization", ana.auth()))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/trainees/" + nino.username() + "/trainings").header("Authorization", ana.auth()))
                .andExpect(status().isForbidden());
        addTraining(ana, nino, levan, "Not mine", "2026-02-01", 30).andExpect(status().isForbidden());
    }

    @Test
    void theApiIsDocumentedWithOpenApi() throws Exception {
        mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/v1/trainees']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/trainees/{username}/activation']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/training-types']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/auth/login']").exists());
    }

    @Test
    void everyResponseCarriesAGeneratedTransactionId() throws Exception {
        String generated = mvc.perform(get("/api/v1/training-types").header("X-Transaction-Id", "client-42"))
                .andReturn().getResponse().getHeader("X-Transaction-Id");

        assertNotEquals(null, generated);
        assertNotEquals("client-42", generated);
    }

    @Test
    void anotherTraineesProfileIsHidden() throws Exception {
        Account nino = registerTrainee("Nino", "Beridze");
        Account ana = registerTrainee("Ana", "Lomidze");

        mvc.perform(get("/api/v1/trainees/" + nino.username()).header("Authorization", ana.auth()))
                .andExpect(status().isForbidden());
    }

    @Test
    void updateAuthenticatesBeforeItAuthorizes() throws Exception {
        Account nino = registerTrainee("Nino", "Beridze");
        String body = """
                {"username":"Someone.Else","firstName":"X","lastName":"Y","isActive":true}""";

        mvc.perform(put("/api/v1/trainees/Someone.Else").contentType(APPLICATION_JSON).content(body)
                        .header("Authorization", basic(nino.username(), "wrongPass1")))
                .andExpect(status().isUnauthorized());
        mvc.perform(put("/api/v1/trainees/" + nino.username()).contentType(APPLICATION_JSON).content(body)
                        .header("Authorization", nino.auth()))
                .andExpect(status().isForbidden());
    }

    @Test
    void theLongestNamesStillProduceAStorableUsername() throws Exception {
        String longest = "a".repeat(255);

        registerTrainee(longest, longest);
        Account second = registerTrainee(longest, longest);

        assertEquals(512, second.username().length());
    }

    @Test
    void eachOperationDocumentsItsOwnResponses() throws Exception {
        mvc.perform(get("/v3/api-docs"))
                .andExpect(jsonPath("$.paths['/api/v1/trainees'].post.responses.201").exists())
                .andExpect(jsonPath("$.paths['/api/v1/trainees'].post.responses.400").exists())
                .andExpect(jsonPath("$.paths['/api/v1/trainees'].post.responses.401").doesNotExist())
                .andExpect(jsonPath("$.paths['/api/v1/trainees/{username}'].get.responses.401").exists())
                .andExpect(jsonPath("$.paths['/api/v1/trainees/{username}'].get.responses.403").exists())
                .andExpect(jsonPath("$.paths['/api/v1/trainers/{username}'].get.responses.403").doesNotExist());
    }
}
