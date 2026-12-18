package com.gymcrm.integration;

import com.gymcrm.config.AppConfig;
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
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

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

class GymCrmIntegrationTest {

    private AnnotationConfigApplicationContext context;
    private GymFacade gym;

    @BeforeEach
    void start() {
        context = new AnnotationConfigApplicationContext(AppConfig.class);
        gym = context.getBean(GymFacade.class);
    }

    @AfterEach
    void stop() {
        context.close();
    }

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
                             String type, LocalDate date, int minutes) {
        gym.addTraining(caller, new NewTraining(trainee.username(), trainer.username(), name, type, date,
                minutes));
    }

    @Test
    void createdProfilesGetGeneratedCredentials() {
        Credentials trainee = newTrainee("Nino", "Beridze");
        Credentials trainer = newTrainer("Levan", "Kapanadze", "Fitness");

        assertEquals("Nino.Beridze", trainee.username());
        assertEquals("Levan.Kapanadze", trainer.username());
        assertEquals(10, trainee.password().length());
        assertEquals(10, trainer.password().length());
        assertTrue(gym.traineeCredentialsMatch(trainee));
        assertTrue(gym.trainerCredentialsMatch(trainer));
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
        assertFalse(gym.trainerCredentialsMatch(new Credentials("Levan.Kapanadze", "whatever1")));
    }

    @Test
    void credentialsMatchOnlyForTheRightRoleAndPassword() {
        Credentials trainee = newTrainee("Nino", "Beridze");
        Credentials trainer = newTrainer("Levan", "Kapanadze", "Fitness");

        assertFalse(gym.trainerCredentialsMatch(trainee));
        assertFalse(gym.traineeCredentialsMatch(trainer));
        assertFalse(gym.traineeCredentialsMatch(new Credentials(trainee.username(), "wrongPass1")));
        assertFalse(gym.traineeCredentialsMatch(new Credentials("Nobody.Here", "wrongPass1")));
        assertFalse(gym.traineeCredentialsMatch(null));
    }

    @Test
    void everyOperationNeedsValidCredentials() {
        Credentials trainee = newTrainee("Nino", "Beridze");
        Credentials trainer = newTrainer("Levan", "Kapanadze", "Fitness");
        Credentials wrong = new Credentials(trainee.username(), "wrongPass1");

        assertThrows(AuthenticationException.class, () -> gym.getTraineeByUsername(wrong, trainee.username()));
        assertThrows(AuthenticationException.class, () -> gym.getTrainerByUsername(wrong, trainer.username()));
        assertThrows(AuthenticationException.class, () -> gym.changeTraineePassword(wrong, "newPassword1"));
        assertThrows(AuthenticationException.class, () -> gym.changeTrainerPassword(trainee, "newPassword1"));
        assertThrows(AuthenticationException.class,
                () -> gym.updateTrainee(wrong, new TraineeUpdate("A", "B", null, null)));
        assertThrows(AuthenticationException.class,
                () -> gym.updateTrainer(trainee, new TrainerUpdate("A", "B", "Yoga")));
        assertThrows(AuthenticationException.class, () -> gym.switchTraineeActivation(wrong));
        assertThrows(AuthenticationException.class, () -> gym.switchTrainerActivation(trainee));
        assertThrows(AuthenticationException.class, () -> gym.deleteTrainee(wrong, trainee.username()));
        assertThrows(AuthenticationException.class,
                () -> gym.getTraineeTrainings(wrong, trainee.username(), null));
        assertThrows(AuthenticationException.class,
                () -> gym.getTrainerTrainings(trainee, trainer.username(), null));
        assertThrows(AuthenticationException.class, () -> gym.getUnassignedTrainers(wrong, trainee.username()));
        assertThrows(AuthenticationException.class,
                () -> gym.updateTraineeTrainers(wrong, trainee.username(), List.of()));
        assertThrows(AuthenticationException.class, () -> gym.addTraining(wrong,
                new NewTraining(trainee.username(), trainer.username(), "Run", "Fitness", LocalDate.now(), 30)));
        assertTrue(gym.traineeCredentialsMatch(trainee));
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
        assertThrows(EntityNotFoundException.class, () -> gym.getTraineeByUsername(trainee, "Nobody.Here"));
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

        gym.changeTraineePassword(trainee, "freshPassword1");
        gym.changeTrainerPassword(trainer, "anotherPass22");

        assertFalse(gym.traineeCredentialsMatch(trainee));
        assertFalse(gym.trainerCredentialsMatch(trainer));
        assertTrue(gym.traineeCredentialsMatch(new Credentials(trainee.username(), "freshPassword1")));
        assertTrue(gym.trainerCredentialsMatch(new Credentials(trainer.username(), "anotherPass22")));
        assertThrows(IllegalArgumentException.class,
                () -> gym.changeTraineePassword(new Credentials(trainee.username(), "freshPassword1"), "short"));
    }

    @Test
    void traineeProfileCanBeUpdated() {
        Credentials trainee = newTrainee("Nino", "Beridze");

        TraineeProfile updated = gym.updateTrainee(trainee,
                new TraineeUpdate("Ana", "Lomidze", LocalDate.of(2000, 1, 2), null));

        TraineeProfile stored = gym.getTraineeByUsername(trainee, trainee.username());
        assertEquals("Ana", updated.firstName());
        assertEquals("Ana", stored.firstName());
        assertEquals("Lomidze", stored.lastName());
        assertEquals(LocalDate.of(2000, 1, 2), stored.dateOfBirth());
        assertNull(stored.address());
        assertEquals("Nino.Beridze", stored.username());
        assertTrue(gym.traineeCredentialsMatch(trainee));
    }

    @Test
    void invalidTraineeUpdateIsRejectedAndNothingChanges() {
        Credentials trainee = newTrainee("Nino", "Beridze");

        assertThrows(IllegalArgumentException.class,
                () -> gym.updateTrainee(trainee, new TraineeUpdate(" ", "Lomidze", null, "Batumi")));

        TraineeProfile stored = gym.getTraineeByUsername(trainee, trainee.username());
        assertEquals("Nino", stored.firstName());
        assertEquals("Tbilisi", stored.address());
    }

    @Test
    void trainerProfileCanBeUpdatedButOnlyToAKnownSpecialization() {
        Credentials trainer = newTrainer("Levan", "Kapanadze", "Fitness");

        TrainerProfile updated = gym.updateTrainer(trainer, new TrainerUpdate("Mari", "Gelashvili", "Yoga"));

        assertEquals("Mari", updated.firstName());
        assertEquals("Yoga", updated.specialization());
        assertThrows(EntityNotFoundException.class,
                () -> gym.updateTrainer(trainer, new TrainerUpdate("Other", "Name", "Chess")));
        TrainerProfile stored = gym.getTrainerByUsername(trainer, trainer.username());
        assertEquals("Mari", stored.firstName());
        assertEquals("Yoga", stored.specialization());
    }

    @Test
    void activationIsSwitchedOnEveryCall() {
        Credentials trainee = newTrainee("Nino", "Beridze");
        Credentials trainer = newTrainer("Levan", "Kapanadze", "Fitness");
        Credentials observerTrainee = newTrainee("Ana", "Lomidze");
        Credentials observerTrainer = newTrainer("Mari", "Gelashvili", "Yoga");

        assertFalse(gym.switchTraineeActivation(trainee));
        assertFalse(gym.getTraineeByUsername(observerTrainee, trainee.username()).active());
        assertTrue(gym.switchTraineeActivation(trainee));
        assertTrue(gym.getTraineeByUsername(observerTrainee, trainee.username()).active());
        assertFalse(gym.switchTrainerActivation(trainer));
        assertFalse(gym.getTrainerByUsername(observerTrainer, trainer.username()).active());
        assertTrue(gym.switchTrainerActivation(trainer));
    }

    @Test
    void deactivatedAccountsCannotAuthenticateButCanBeReactivated() {
        Credentials trainee = newTrainee("Nino", "Beridze");
        Credentials trainer = newTrainer("Levan", "Kapanadze", "Fitness");

        gym.switchTraineeActivation(trainee);
        gym.switchTrainerActivation(trainer);

        assertFalse(gym.traineeCredentialsMatch(trainee));
        assertFalse(gym.trainerCredentialsMatch(trainer));
        assertThrows(AuthenticationException.class, () -> gym.getTraineeByUsername(trainee, trainee.username()));
        assertThrows(AuthenticationException.class, () -> gym.changeTraineePassword(trainee, "newPassword1"));
        assertThrows(AuthenticationException.class, () -> gym.getTrainerTrainings(trainer, trainer.username(), null));
        assertThrows(AuthenticationException.class, () -> gym.getTrainerByUsername(trainee, trainer.username()));

        assertTrue(gym.switchTraineeActivation(trainee));
        assertTrue(gym.switchTrainerActivation(trainer));
        assertTrue(gym.traineeCredentialsMatch(trainee));
        assertTrue(gym.trainerCredentialsMatch(trainer));
    }

    @Test
    void activationSwitchStillRequiresTheRightPassword() {
        Credentials trainee = newTrainee("Nino", "Beridze");

        assertThrows(AuthenticationException.class,
                () -> gym.switchTraineeActivation(new Credentials(trainee.username(), "wrongPass1")));
        assertTrue(gym.traineeCredentialsMatch(trainee));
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
        assertThrows(AccessDeniedException.class, () -> gym.getTraineeTrainings(nino, ana.username(), null));
        assertThrows(AccessDeniedException.class, () -> gym.getUnassignedTrainers(nino, ana.username()));
        assertThrows(AccessDeniedException.class,
                () -> gym.updateTraineeTrainers(nino, ana.username(), List.of()));
        assertTrue(gym.traineeCredentialsMatch(ana));
    }

    @Test
    void trainingCanBeAddedByItsTraineeOrTrainerOnly() {
        Credentials trainee = newTrainee("Nino", "Beridze");
        Credentials trainer = newTrainer("Levan", "Kapanadze", "Fitness");
        Credentials outsider = newTrainee("Ana", "Lomidze");
        LocalDate date = LocalDate.of(2026, 3, 1);

        TrainingInfo byTrainee = gym.addTraining(trainee, new NewTraining(trainee.username(),
                trainer.username(), "Morning run", "fitness", date, 45));
        addTraining(trainer, trainee, trainer, "Evening run", "Fitness", date.plusDays(1), 30);

        assertEquals("Morning run", byTrainee.name());
        assertEquals("Fitness", byTrainee.trainingType());
        assertEquals("Nino Beridze", byTrainee.traineeName());
        assertEquals("Levan Kapanadze", byTrainee.trainerName());
        assertEquals(2, gym.getTraineeTrainings(trainee, trainee.username(), null).size());
        assertThrows(AccessDeniedException.class,
                () -> addTraining(outsider, trainee, trainer, "Sneaky", "Fitness", date, 30));
    }

    @Test
    void addingATrainingValidatesTheRequest() {
        Credentials trainee = newTrainee("Nino", "Beridze");
        Credentials trainer = newTrainer("Levan", "Kapanadze", "Fitness");
        LocalDate date = LocalDate.of(2026, 3, 1);

        assertThrows(IllegalArgumentException.class,
                () -> addTraining(trainee, trainee, trainer, " ", "Fitness", date, 30));
        assertThrows(IllegalArgumentException.class,
                () -> addTraining(trainee, trainee, trainer, "Run", "Fitness", null, 30));
        assertThrows(IllegalArgumentException.class,
                () -> addTraining(trainee, trainee, trainer, "Run", "Fitness", date, 0));
        assertThrows(EntityNotFoundException.class,
                () -> addTraining(trainee, trainee, trainer, "Run", "Chess", date, 30));
        assertThrows(EntityNotFoundException.class, () -> gym.addTraining(trainee,
                new NewTraining(trainee.username(), "Ghost.Trainer", "Run", "Fitness", date, 30)));
        assertTrue(gym.getTraineeTrainings(trainee, trainee.username(), null).isEmpty());
    }

    @Test
    void traineeTrainingsCanBeFiltered() {
        Credentials trainee = newTrainee("Nino", "Beridze");
        Credentials fitness = newTrainer("Levan", "Kapanadze", "Fitness");
        Credentials yoga = newTrainer("Mari", "Gelashvili", "Yoga");
        addTraining(trainee, trainee, fitness, "Run", "Fitness", LocalDate.of(2026, 1, 10), 30);
        addTraining(trainee, trainee, yoga, "Flow", "Yoga", LocalDate.of(2026, 2, 10), 60);
        addTraining(trainee, trainee, fitness, "Weights", "Resistance", LocalDate.of(2026, 3, 10), 45);

        List<TrainingInfo> all = gym.getTraineeTrainings(trainee, trainee.username(), null);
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
        addTraining(trainer, nino, trainer, "Run", "Fitness", LocalDate.of(2026, 1, 10), 30);
        addTraining(trainer, ana, trainer, "Weights", "Resistance", LocalDate.of(2026, 3, 10), 45);

        List<TrainingInfo> all = gym.getTrainerTrainings(trainer, trainer.username(), null);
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
                () -> gym.getTrainerTrainings(trainer, nino.username(), null));
    }

    @Test
    void deletingATraineeAlsoDeletesTheirTrainingsAndAssignments() {
        Credentials nino = newTrainee("Nino", "Beridze");
        Credentials ana = newTrainee("Ana", "Lomidze");
        Credentials trainer = newTrainer("Levan", "Kapanadze", "Fitness");
        gym.updateTraineeTrainers(nino, nino.username(), List.of(trainer.username()));
        gym.updateTraineeTrainers(ana, ana.username(), List.of(trainer.username()));
        addTraining(nino, nino, trainer, "Run", "Fitness", LocalDate.of(2026, 1, 10), 30);
        addTraining(nino, nino, trainer, "Weights", "Resistance", LocalDate.of(2026, 1, 11), 30);
        addTraining(ana, ana, trainer, "Stretch", "Stretching", LocalDate.of(2026, 1, 12), 30);

        gym.deleteTrainee(nino, nino.username());

        assertFalse(gym.traineeCredentialsMatch(nino));
        assertThrows(AuthenticationException.class,
                () -> gym.getTraineeByUsername(nino, nino.username()));
        List<TrainingInfo> left = gym.getTrainerTrainings(trainer, trainer.username(), null);
        assertEquals(1, left.size());
        assertEquals("Stretch", left.get(0).name());
        TrainerProfile trainerProfile = gym.getTrainerByUsername(trainer, trainer.username());
        assertEquals(1, trainerProfile.trainees().size());
        assertEquals(ana.username(), trainerProfile.trainees().get(0).username());
        assertTrue(gym.trainerCredentialsMatch(trainer));
        assertTrue(gym.traineeCredentialsMatch(ana));
    }

    @Test
    void deletedUsernameCanBeGeneratedAgain() {
        Credentials first = newTrainee("Nino", "Beridze");
        gym.deleteTrainee(first, first.username());

        Credentials second = newTrainee("Nino", "Beridze");

        assertEquals("Nino.Beridze", second.username());
        assertNotEquals(first.password(), second.password());
        assertFalse(gym.traineeCredentialsMatch(first));
        assertTrue(gym.traineeCredentialsMatch(second));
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
