package com.gymcrm.storage;

import com.gymcrm.model.Trainee;
import com.gymcrm.model.Training;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.BeanInitializationException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StorageDataLoaderTest {

    private static final String NINO = "{\"userId\":7,\"firstName\":\"Nino\",\"lastName\":\"Chikovani\","
            + "\"username\":\"Nino.Chikovani\"}";

    @TempDir
    Path dir;

    private StorageDataLoader loaderFor(String json) throws IOException {
        Path file = dir.resolve("seed.json");
        Files.writeString(file, json);
        StorageDataLoader loader = new StorageDataLoader();
        loader.setInitFile(file.toUri().toString());
        return loader;
    }

    private EntityStorage<Trainee> traineeStorage() {
        return new EntityStorage<>("trainees", Trainee.class, Trainee::copy);
    }

    private void assertSeedRejected(String json) throws IOException {
        StorageDataLoader loader = loaderFor(json);
        EntityStorage<Trainee> storage = traineeStorage();

        assertThrows(BeanInitializationException.class,
                () -> loader.postProcessAfterInitialization(storage, "traineeStorage"));
        assertTrue(storage.findAll().isEmpty());
    }

    @Test
    void fillsStorageFromSectionWithItsNamespace() throws IOException {
        StorageDataLoader loader = loaderFor("{\"trainees\":[" + NINO + "]}");
        EntityStorage<Trainee> storage = traineeStorage();

        loader.postProcessAfterInitialization(storage, "traineeStorage");

        assertEquals(1, storage.size());
        assertEquals("Nino", storage.findById(7L).orElseThrow().getFirstName());
    }

    @Test
    void otherBeansAreReturnedUntouched() throws IOException {
        StorageDataLoader loader = loaderFor("{}");
        Object bean = new Object();

        assertSame(bean, loader.postProcessAfterInitialization(bean, "anything"));
    }

    @Test
    void missingSectionFailsFast() throws IOException {
        assertSeedRejected("{\"trainee\":[" + NINO + "]}");
    }

    @Test
    void sectionThatIsNotAnArrayFailsFast() throws IOException {
        assertSeedRejected("{\"trainees\":{}}");
    }

    @Test
    void rootThatIsNotAnObjectFailsFast() throws IOException {
        assertSeedRejected("[]");
    }

    @Test
    void missingFileFailsFast() {
        StorageDataLoader loader = new StorageDataLoader();
        loader.setInitFile("file:/no/such/seed.json");
        EntityStorage<Trainee> storage = traineeStorage();

        assertThrows(BeanInitializationException.class,
                () -> loader.postProcessAfterInitialization(storage, "traineeStorage"));
    }

    @Test
    void malformedJsonFailsFast() throws IOException {
        assertSeedRejected("{ this is not json");
    }

    @Test
    void unparsableRecordFailsFast() throws IOException {
        assertSeedRejected("{\"trainees\":[{\"userId\":\"abc\"}]}");
    }

    @Test
    void duplicateIdsFailFast() throws IOException {
        StorageDataLoader loader = loaderFor("{\"trainees\":[" + NINO + "," + NINO + "]}");
        EntityStorage<Trainee> storage = traineeStorage();

        assertThrows(BeanInitializationException.class,
                () -> loader.postProcessAfterInitialization(storage, "traineeStorage"));
    }

    @Test
    void userWithoutNamesFailsFast() throws IOException {
        assertSeedRejected("{\"trainees\":[{\"userId\":1,\"username\":\"x\"}]}");
    }

    @Test
    void recordWithoutIdFailsFast() throws IOException {
        assertSeedRejected("{\"trainees\":[{\"firstName\":\"A\",\"lastName\":\"B\",\"username\":\"A.B\"}]}");
    }

    @Test
    void trainingWithoutParticipantsFailsFast() throws IOException {
        StorageDataLoader loader = loaderFor("{\"trainings\":[{\"id\":1,\"trainingName\":\"Flow\"}]}");
        EntityStorage<Training> storage = new EntityStorage<>("trainings", Training.class, Training::copy);

        assertThrows(BeanInitializationException.class,
                () -> loader.postProcessAfterInitialization(storage, "trainingStorage"));
    }
}
