package com.gymcrm.integration;

import com.gymcrm.dto.Credentials;
import com.gymcrm.dto.NewTraining;
import com.gymcrm.dto.TraineeProfile;
import com.gymcrm.dto.TraineeTrainingCriteria;
import com.gymcrm.dto.TraineeUpdate;
import com.gymcrm.dto.TrainerProfile;
import com.gymcrm.dto.TrainerSummary;
import com.gymcrm.dto.TrainerTrainingCriteria;
import com.gymcrm.dto.TrainerUpdate;
import com.gymcrm.dto.TrainingInfo;
import com.gymcrm.exception.AccessDeniedException;
import com.gymcrm.exception.AuthenticationException;
import com.gymcrm.exception.EntityNotFoundException;
import com.gymcrm.facade.GymFacade;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GymCrmIntegrationTest extends IntegrationTestSupport {

    @Autowired
    private GymFacade gym;

    private static List<String> names(List<TrainingInfo> trainings) {
        return trainings.stream().map(TrainingInfo::name).toList();
    }

    private Credentials newTrainee(String first, String last) {
        return gym.createTrainee(first, last, LocalDate.of(1995, 4, 12), "Tbilisi");
    }

    private Credentials newTrainer(String first, String last, String specialization) {
        return gym.createTrainer(first, last, specialization);
    }

    private void addTraining(Credentials caller, Credentials trainee, Credentials trainer, String name,
                             LocalDate date, int minutes) {
        gym.addTraining(caller, new NewTraining(trainee.username(), trainer.username(), name, date,
                minutes));
    }

    private boolean traineeCanSignIn(Credentials credentials) {
        try {
            gym.getTraineeByUsername(credentials, credentials.username());
            return true;
        } catch (AuthenticationException e) {
            return false;
        }
    }

    private boolean trainerCanSignIn(Credentials credentials) {
        try {
            gym.getTrainerByUsername(credentials, credentials.username());
            return true;
        } catch (AuthenticationException e) {
            return false;
        }
    }

    @Test
    void createdProfilesGetGeneratedCredentials() {
        Credentials trainee = newTrainee("Nino", "Beridze");
        Credentials trainer = newTrainer("Levan", "Kapanadze", "Fitness");

        assertEquals("Nino.Beridze", trainee.username());
        assertEquals("Levan.Kapanadze", trainer.username());
        assertEquals(10, trainee.password().length());
        assertEquals(10, trainer.password().length());
        assertTrue(traineeCanSignIn(trainee));
        assertTrue(trainerCanSignIn(trainer));
    }

    @Test
    void usernamesGetASerialNumberWhenTheNameIsTaken() {
        Credentials first = newTrainee("Davit", "Maisuradze");
        Credentials second = newTrainee("davit", "maisuradze");
        Credentials third = newTrainer("Davit", "Maisuradze", "Yoga");

        assertEquals("Davit.Maisuradze", first.username());
        assertEquals("davit.maisuradze1", second.username());
        assertEquals("Davit.Maisuradze2", third.username());
    }

    @Test
    void createRequiresMandatoryFields() {
        assertThrows(IllegalArgumentException.class, () -> gym.createTrainee(" ", "Beridze", null, null));
        assertThrows(IllegalArgumentException.class, () -> gym.createTrainer("Levan", "Kapanadze", null));
        assertThrows(EntityNotFoundException.class, () -> gym.createTrainer("Levan", "Kapanadze", "Chess"));
        assertFalse(trainerCanSignIn(new Credentials("Levan.Kapanadze", "whatever1")));
    }

    @Test
    void everyOperationNeedsValidCredentials() {
        Credentials trainee = newTrainee("Nino", "Beridze");
        Credentials trainer = newTrainer("Levan", "Kapanadze", "Fitness");
        Credentials wrong = new Credentials(trainee.username(), "wrongPass1");

        assertThrows(AuthenticationException.class, () -> gym.getTraineeByUsername(wrong, trainee.username()));
        assertThrows(AuthenticationException.class, () -> gym.getTrainerByUsername(wrong, trainer.username()));
        assertThrows(AuthenticationException.class, () -> gym.changePassword(wrong, "newPassword1"));
        assertThrows(AuthenticationException.class,
                () -> gym.updateTrainee(wrong, trainee.username(),
                        new TraineeUpdate(trainee.username(), "A", "B", null, null, true)));
        assertThrows(AuthenticationException.class,
                () -> gym.updateTrainer(trainee, trainer.username(),
                        new TrainerUpdate(trainer.username(), "A", "B", true)));
        assertThrows(AuthenticationException.class, () -> gym.setTraineeActive(wrong, trainee.username(), false));
        assertThrows(AuthenticationException.class, () -> gym.setTrainerActive(trainee, trainer.username(), false));
        assertThrows(AuthenticationException.class, () -> gym.deleteTrainee(wrong, trainee.username()));
        assertThrows(AuthenticationException.class,
                () -> gym.getTraineeTrainings(wrong, trainee.username(), new TraineeTrainingCriteria(null, null, null, null)));
        assertThrows(AuthenticationException.class,
                () -> gym.getTrainerTrainings(trainee, trainer.username(), new TrainerTrainingCriteria(null, null, null)));
        assertThrows(AuthenticationException.class, () -> gym.getUnassignedTrainers(wrong, trainee.username()));
        assertThrows(AuthenticationException.class,
                () -> gym.updateTraineeTrainers(wrong, trainee.username(), List.of()));
        assertThrows(AuthenticationException.class, () -> gym.addTraining(wrong,
                new NewTraining(trainee.username(), trainer.username(), "Run", LocalDate.now(), 30)));
        assertTrue(traineeCanSignIn(trainee));
    }

    @Test
    void profilesCanBeSelectedByUsername() {
        Credentials trainee = newTrainee("Nino", "Beridze");
        Credentials trainer = newTrainer("Levan", "Kapanadze", "Fitness");

        TraineeProfile traineeProfile = gym.getTraineeByUsername(trainee, trainee.username());
        TrainerProfile trainerProfile = gym.getTrainerByUsername(trainer, trainer.username());

        assertEquals("Nino", traineeProfile.firstName());
        assertEquals("Tbilisi", traineeProfile.address());
        assertEquals(LocalDate.of(1995, 4, 12), traineeProfile.dateOfBirth());
        assertTrue(traineeProfile.active());
        assertTrue(traineeProfile.trainers().isEmpty());
        assertEquals("Levan", trainerProfile.firstName());
        assertEquals("Fitness", trainerProfile.specialization());
        assertTrue(trainerProfile.trainees().isEmpty());
        assertThrows(AccessDeniedException.class, () -> gym.getTraineeByUsername(trainee, "Nobody.Here"));
        assertThrows(EntityNotFoundException.class, () -> gym.getTrainerByUsername(trainer, trainee.username()));
    }

    @Test
    void profileSelectionRequiresTheSameRoleAsTheProfile() {
        Credentials trainee = newTrainee("Nino", "Beridze");
        Credentials trainer = newTrainer("Levan", "Kapanadze", "Fitness");

        assertThrows(AuthenticationException.class, () -> gym.getTraineeByUsername(trainer, trainee.username()));
        assertThrows(AuthenticationException.class, () -> gym.getTrainerByUsername(trainee, trainer.username()));
        assertEquals("Nino", gym.getTraineeByUsername(trainee, trainee.username()).firstName());
        assertEquals("Levan", gym.getTrainerByUsername(trainer, trainer.username()).firstName());
    }

    @Test
    void passwordCanBeChangedAndOldOneStopsWorking() {
        Credentials trainee = newTrainee("Nino", "Beridze");
        Credentials trainer = newTrainer("Levan", "Kapanadze", "Fitness");

        gym.changePassword(trainee, "freshPassword1");
        gym.changePassword(trainer, "anotherPass22");

        assertFalse(traineeCanSignIn(trainee));
        assertFalse(trainerCanSignIn(trainer));
        assertTrue(traineeCanSignIn(new Credentials(trainee.username(), "freshPassword1")));
        assertTrue(trainerCanSignIn(new Credentials(trainer.username(), "anotherPass22")));
        assertThrows(IllegalArgumentException.class,
                () -> gym.changePassword(new Credentials(trainee.username(), "freshPassword1"), "short"));
    }

    @Test
    void traineeProfileCanBeUpdated() {
        Credentials trainee = newTrainee("Nino", "Beridze");

        TraineeProfile updated = gym.updateTrainee(trainee, trainee.username(),
                new TraineeUpdate(trainee.username(), "Ana", "Lomidze", LocalDate.of(2000, 1, 2), null, true));

        TraineeProfile stored = gym.getTraineeByUsername(trainee, trainee.username());
        assertEquals("Ana", updated.firstName());
        assertEquals("Ana", stored.firstName());
        assertEquals("Lomidze", stored.lastName());
        assertEquals(LocalDate.of(2000, 1, 2), stored.dateOfBirth());
        assertNull(stored.address());
        assertEquals("Nino.Beridze", stored.username());
        assertTrue(traineeCanSignIn(trainee));
    }

    @Test
    void invalidTraineeUpdateIsRejectedAndNothingChanges() {
        Credentials trainee = newTrainee("Nino", "Beridze");

        assertThrows(IllegalArgumentException.class,
                () -> gym.updateTrainee(trainee, trainee.username(),
                        new TraineeUpdate(trainee.username(), " ", "Lomidze", null, "Batumi", true)));

        TraineeProfile stored = gym.getTraineeByUsername(trainee, trainee.username());
        assertEquals("Nino", stored.firstName());
        assertEquals("Tbilisi", stored.address());
    }

    @Test
    void deactivatedAccountsCannotAuthenticateButCanBeReactivated() {
        Credentials trainee = newTrainee("Nino", "Beridze");
        Credentials trainer = newTrainer("Levan", "Kapanadze", "Fitness");

        gym.setTraineeActive(trainee, trainee.username(), false);
        gym.setTrainerActive(trainer, trainer.username(), false);

        assertFalse(traineeCanSignIn(trainee));
        assertFalse(trainerCanSignIn(trainer));
        assertThrows(AuthenticationException.class, () -> gym.getTraineeByUsername(trainee, trainee.username()));
        assertThrows(AuthenticationException.class, () -> gym.changePassword(trainee, "newPassword1"));
        assertThrows(AuthenticationException.class, () -> gym.getTrainerTrainings(trainer, trainer.username(), new TrainerTrainingCriteria(null, null, null)));
        assertThrows(AuthenticationException.class, () -> gym.getTrainerByUsername(trainee, trainer.username()));

        gym.setTraineeActive(trainee, trainee.username(), true);
        gym.setTrainerActive(trainer, trainer.username(), true);
        assertTrue(traineeCanSignIn(trainee));
        assertTrue(trainerCanSignIn(trainer));
    }

    @Test
    void trainersCanBeAssignedAndReplaced() {
        Credentials trainee = newTrainee("Nino", "Beridze");
        Credentials fitness = newTrainer("Levan", "Kapanadze", "Fitness");
        Credentials yoga = newTrainer("Mari", "Gelashvili", "Yoga");
        Credentials zumba = newTrainer("Tamar", "Chikovani", "Zumba");

        assertEquals(3, gym.getUnassignedTrainers(trainee, trainee.username()).size());

        List<TrainerSummary> assigned =
                gym.updateTraineeTrainers(trainee, trainee.username(), List.of(fitness.username(), yoga.username()));

        assertEquals(2, assigned.size());
        assertEquals(2, gym.getTraineeByUsername(trainee, trainee.username()).trainers().size());
        List<TrainerSummary> unassigned = gym.getUnassignedTrainers(trainee, trainee.username());
        assertEquals(1, unassigned.size());
        assertEquals(zumba.username(), unassigned.get(0).username());
        assertEquals(1, gym.getTrainerByUsername(fitness, fitness.username()).trainees().size());

        gym.updateTraineeTrainers(trainee, trainee.username(), List.of(zumba.username()));

        TraineeProfile profile = gym.getTraineeByUsername(trainee, trainee.username());
        assertEquals(1, profile.trainers().size());
        assertEquals(zumba.username(), profile.trainers().get(0).username());
        assertEquals(2, gym.getUnassignedTrainers(trainee, trainee.username()).size());
        assertTrue(gym.getTrainerByUsername(fitness, fitness.username()).trainees().isEmpty());

        gym.updateTraineeTrainers(trainee, trainee.username(), List.of());
        assertTrue(gym.getTraineeByUsername(trainee, trainee.username()).trainers().isEmpty());
    }

    @Test
    void unknownTrainerInTheListRollsEverythingBack() {
        Credentials trainee = newTrainee("Nino", "Beridze");
        Credentials fitness = newTrainer("Levan", "Kapanadze", "Fitness");
        gym.updateTraineeTrainers(trainee, trainee.username(), List.of(fitness.username()));

        assertThrows(EntityNotFoundException.class, () -> gym.updateTraineeTrainers(trainee, trainee.username(),
                List.of(fitness.username(), "Ghost.Trainer")));

        List<TrainerSummary> kept = gym.getTraineeByUsername(trainee, trainee.username()).trainers();
        assertEquals(1, kept.size());
        assertEquals(fitness.username(), kept.get(0).username());
    }

    @Test
    void anotherTraineesDataIsOffLimits() {
        Credentials nino = newTrainee("Nino", "Beridze");
        Credentials ana = newTrainee("Ana", "Lomidze");
        newTrainer("Levan", "Kapanadze", "Fitness");

        assertThrows(AccessDeniedException.class, () -> gym.deleteTrainee(nino, ana.username()));
        assertThrows(AccessDeniedException.class, () -> gym.getTraineeTrainings(nino, ana.username(), new TraineeTrainingCriteria(null, null, null, null)));
        assertThrows(AccessDeniedException.class, () -> gym.getUnassignedTrainers(nino, ana.username()));
        assertThrows(AccessDeniedException.class,
                () -> gym.updateTraineeTrainers(nino, ana.username(), List.of()));
        assertTrue(traineeCanSignIn(ana));
    }

    @Test
    void trainingCanBeAddedByItsTraineeOrTrainerOnly() {
        Credentials trainee = newTrainee("Nino", "Beridze");
        Credentials trainer = newTrainer("Levan", "Kapanadze", "Fitness");
        Credentials outsider = newTrainee("Ana", "Lomidze");
        LocalDate date = LocalDate.of(2026, 3, 1);

        TrainingInfo byTrainee = gym.addTraining(trainee, new NewTraining(trainee.username(),
                trainer.username(), "Morning run", date, 45));
        addTraining(trainer, trainee, trainer, "Evening run", date.plusDays(1), 30);

        assertEquals("Morning run", byTrainee.name());
        assertEquals("Fitness", byTrainee.trainingType());
        assertEquals("Nino Beridze", byTrainee.traineeName());
        assertEquals("Levan Kapanadze", byTrainee.trainerName());
        assertEquals(2, gym.getTraineeTrainings(trainee, trainee.username(), new TraineeTrainingCriteria(null, null, null, null)).size());
        assertThrows(AccessDeniedException.class,
                () -> addTraining(outsider, trainee, trainer, "Sneaky", date, 30));
    }

    @Test
    void addingATrainingValidatesTheRequest() {
        Credentials trainee = newTrainee("Nino", "Beridze");
        Credentials trainer = newTrainer("Levan", "Kapanadze", "Fitness");
        LocalDate date = LocalDate.of(2026, 3, 1);

        assertThrows(IllegalArgumentException.class,
                () -> addTraining(trainee, trainee, trainer, " ", date, 30));
        assertThrows(IllegalArgumentException.class,
                () -> addTraining(trainee, trainee, trainer, "Run", null, 30));
        assertThrows(IllegalArgumentException.class,
                () -> addTraining(trainee, trainee, trainer, "Run", date, 0));
        assertThrows(EntityNotFoundException.class, () -> gym.addTraining(trainee,
                new NewTraining(trainee.username(), "Ghost.Trainer", "Run", date, 30)));
        assertTrue(gym.getTraineeTrainings(trainee, trainee.username(), new TraineeTrainingCriteria(null, null, null, null)).isEmpty());
    }

    @Test
    void traineeTrainingsCanBeFiltered() {
        Credentials trainee = newTrainee("Nino", "Beridze");
        Credentials fitness = newTrainer("Levan", "Kapanadze", "Fitness");
        Credentials yoga = newTrainer("Mari", "Gelashvili", "Yoga");
        Credentials resistance = newTrainer("Levan", "Kapanadze", "Resistance");
        addTraining(trainee, trainee, fitness, "Run", LocalDate.of(2026, 1, 10), 30);
        addTraining(trainee, trainee, yoga, "Flow", LocalDate.of(2026, 2, 10), 60);
        addTraining(trainee, trainee, resistance, "Weights", LocalDate.of(2026, 3, 10), 45);

        List<TrainingInfo> all = gym.getTraineeTrainings(trainee, trainee.username(), new TraineeTrainingCriteria(null, null, null, null));
        List<TrainingInfo> fromFebruary = gym.getTraineeTrainings(trainee, trainee.username(),
                new TraineeTrainingCriteria(LocalDate.of(2026, 2, 1), null, null, null));
        List<TrainingInfo> untilFebruary = gym.getTraineeTrainings(trainee, trainee.username(),
                new TraineeTrainingCriteria(null, LocalDate.of(2026, 2, 10), null, null));
        List<TrainingInfo> byTrainer = gym.getTraineeTrainings(trainee, trainee.username(),
                new TraineeTrainingCriteria(null, null, "KAPANADZE", null));
        List<TrainingInfo> byType = gym.getTraineeTrainings(trainee, trainee.username(),
                new TraineeTrainingCriteria(null, null, null, "yoga"));
        List<TrainingInfo> combined = gym.getTraineeTrainings(trainee, trainee.username(),
                new TraineeTrainingCriteria(LocalDate.of(2026, 2, 1), LocalDate.of(2026, 12, 31), "Levan",
                        "Resistance"));
        List<TrainingInfo> none = gym.getTraineeTrainings(trainee, trainee.username(),
                new TraineeTrainingCriteria(null, null, "Nobody", null));

        assertEquals(List.of("Run", "Flow", "Weights"), all.stream().map(TrainingInfo::name).toList());
        assertEquals(List.of("Flow", "Weights"), fromFebruary.stream().map(TrainingInfo::name).toList());
        assertEquals(List.of("Run", "Flow"), untilFebruary.stream().map(TrainingInfo::name).toList());
        assertEquals(List.of("Run", "Weights"), byTrainer.stream().map(TrainingInfo::name).toList());
        assertEquals(List.of("Flow"), byType.stream().map(TrainingInfo::name).toList());
        assertEquals(List.of("Weights"), combined.stream().map(TrainingInfo::name).toList());
        assertTrue(none.isEmpty());
        assertEquals(List.of("Run", "Weights"), names(gym.getTraineeTrainings(trainee, trainee.username(),
                new TraineeTrainingCriteria(null, null, "Levan Kapanadze", null))));
        assertEquals(List.of("Run", "Weights"), names(gym.getTraineeTrainings(trainee, trainee.username(),
                new TraineeTrainingCriteria(null, null, "  kapanadze   LEVAN ", null))));
        assertEquals(List.of("Flow"), names(gym.getTraineeTrainings(trainee, trainee.username(),
                new TraineeTrainingCriteria(null, null, "Mari Gelashvili", null))));
        assertTrue(gym.getTraineeTrainings(trainee, trainee.username(),
                new TraineeTrainingCriteria(null, null, "Levan Gelashvili", null)).isEmpty());
        assertThrows(IllegalArgumentException.class, () -> gym.getTraineeTrainings(trainee, trainee.username(),
                new TraineeTrainingCriteria(LocalDate.of(2026, 5, 1), LocalDate.of(2026, 4, 1), null, null)));
    }

    @Test
    void trainerTrainingsCanBeFiltered() {
        Credentials nino = newTrainee("Nino", "Beridze");
        Credentials ana = newTrainee("Ana", "Lomidze");
        Credentials trainer = newTrainer("Levan", "Kapanadze", "Fitness");
        addTraining(trainer, nino, trainer, "Run", LocalDate.of(2026, 1, 10), 30);
        addTraining(trainer, ana, trainer, "Weights", LocalDate.of(2026, 3, 10), 45);

        List<TrainingInfo> all = gym.getTrainerTrainings(trainer, trainer.username(), new TrainerTrainingCriteria(null, null, null));
        List<TrainingInfo> byTrainee = gym.getTrainerTrainings(trainer, trainer.username(),
                new TrainerTrainingCriteria(null, null, "lomidze"));
        List<TrainingInfo> inRange = gym.getTrainerTrainings(trainer, trainer.username(),
                new TrainerTrainingCriteria(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 2, 1), null));

        assertEquals(2, all.size());
        assertEquals(List.of("Weights"), byTrainee.stream().map(TrainingInfo::name).toList());
        assertEquals(List.of("Run"), inRange.stream().map(TrainingInfo::name).toList());
        assertEquals(List.of("Weights"), names(gym.getTrainerTrainings(trainer, trainer.username(),
                new TrainerTrainingCriteria(null, null, "Ana Lomidze"))));
        assertEquals(List.of("Run"), names(gym.getTrainerTrainings(trainer, trainer.username(),
                new TrainerTrainingCriteria(null, null, "beridze nino"))));
        assertTrue(gym.getTrainerTrainings(trainer, trainer.username(),
                new TrainerTrainingCriteria(null, null, "Nino Lomidze")).isEmpty());
        assertThrows(AccessDeniedException.class,
                () -> gym.getTrainerTrainings(trainer, nino.username(), new TrainerTrainingCriteria(null, null, null)));
    }

    @Test
    void deletingATraineeAlsoDeletesTheirTrainingsAndAssignments() {
        Credentials nino = newTrainee("Nino", "Beridze");
        Credentials ana = newTrainee("Ana", "Lomidze");
        Credentials trainer = newTrainer("Levan", "Kapanadze", "Fitness");
        gym.updateTraineeTrainers(nino, nino.username(), List.of(trainer.username()));
        gym.updateTraineeTrainers(ana, ana.username(), List.of(trainer.username()));
        addTraining(nino, nino, trainer, "Run", LocalDate.of(2026, 1, 10), 30);
        addTraining(nino, nino, trainer, "Weights", LocalDate.of(2026, 1, 11), 30);
        addTraining(ana, ana, trainer, "Stretch", LocalDate.of(2026, 1, 12), 30);

        gym.deleteTrainee(nino, nino.username());

        assertFalse(traineeCanSignIn(nino));
        assertThrows(AuthenticationException.class,
                () -> gym.getTraineeByUsername(nino, nino.username()));
        List<TrainingInfo> left = gym.getTrainerTrainings(trainer, trainer.username(), new TrainerTrainingCriteria(null, null, null));
        assertEquals(1, left.size());
        assertEquals("Stretch", left.get(0).name());
        TrainerProfile trainerProfile = gym.getTrainerByUsername(trainer, trainer.username());
        assertEquals(1, trainerProfile.trainees().size());
        assertEquals(ana.username(), trainerProfile.trainees().get(0).username());
        assertTrue(trainerCanSignIn(trainer));
        assertTrue(traineeCanSignIn(ana));
    }

    @Test
    void deletedUsernameCanBeGeneratedAgain() {
        Credentials first = newTrainee("Nino", "Beridze");
        gym.deleteTrainee(first, first.username());

        Credentials second = newTrainee("Nino", "Beridze");

        assertEquals("Nino.Beridze", second.username());
        assertNotEquals(first.password(), second.password());
        assertFalse(traineeCanSignIn(first));
        assertTrue(traineeCanSignIn(second));
    }

    @Test
    void concurrentRegistrationsNeverShareAUsername() throws Exception {
        int threads = 16;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch start = new CountDownLatch(1);
        try {
            List<Future<String>> results = new ArrayList<>();
            for (int i = 0; i < threads; i++) {
                boolean asTrainee = i % 2 == 0;
                results.add(pool.submit(() -> {
                    start.await();
                    if (asTrainee) {
                        return newTrainee("Davit", "Maisuradze").username();
                    }
                    return newTrainer("Davit", "Maisuradze", "Yoga").username();
                }));
            }
            start.countDown();

            Set<String> usernames = new HashSet<>();
            for (Future<String> result : results) {
                usernames.add(result.get(30, TimeUnit.SECONDS));
            }

            assertEquals(threads, usernames.size());
        } finally {
            pool.shutdownNow();
        }
    }
}