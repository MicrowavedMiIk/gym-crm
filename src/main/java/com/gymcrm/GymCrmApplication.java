package com.gymcrm;

import com.gymcrm.config.AppConfig;
import com.gymcrm.dto.Credentials;
import com.gymcrm.dto.NewTraining;
import com.gymcrm.dto.TraineeTrainingCriteria;
import com.gymcrm.dto.TraineeUpdate;
import com.gymcrm.dto.TrainerTrainingCriteria;
import com.gymcrm.facade.GymFacade;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

import java.time.LocalDate;
import java.util.List;

public class GymCrmApplication {

    public static void main(String[] args) {
        try (AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext(AppConfig.class)) {
            GymFacade gym = context.getBean(GymFacade.class);

            heading("Creating profiles");
            Credentials nino = gym.createTrainee("Nino", "Beridze", LocalDate.of(1995, 4, 12), "Tbilisi");
            Credentials levan = gym.createTrainer("Levan", "Kapanadze", "Fitness");
            Credentials mari = gym.createTrainer("Mari", "Gelashvili", "Yoga");
            System.out.println(nino + " " + levan + " " + mari);
            System.out.println("trainee login works: " + gym.traineeCredentialsMatch(nino));
            System.out.println("trainer login works with trainee data: " + gym.trainerCredentialsMatch(nino));

            heading("Assigning trainers");
            System.out.println("not assigned yet: " + gym.getUnassignedTrainers(nino, nino.username()));
            gym.updateTraineeTrainers(nino, nino.username(), List.of(levan.username()));
            System.out.println("not assigned now: " + gym.getUnassignedTrainers(nino, nino.username()));

            heading("Adding trainings");
            gym.addTraining(levan, new NewTraining(nino.username(), levan.username(), "Morning run", "Fitness",
                    LocalDate.of(2026, 3, 1), 45));
            gym.addTraining(nino, new NewTraining(nino.username(), mari.username(), "Evening flow", "Yoga",
                    LocalDate.of(2026, 3, 10), 60));
            System.out.println(gym.getTraineeTrainings(nino, nino.username(), TraineeTrainingCriteria.none()));
            System.out.println(gym.getTraineeTrainings(nino, nino.username(),
                    new TraineeTrainingCriteria(LocalDate.of(2026, 3, 5), null, null, "yoga")));

            heading("Profile changes");
            gym.updateTrainee(nino, new TraineeUpdate("Nino", "Beridze", LocalDate.of(1995, 4, 12), "Batumi"));
            System.out.println(gym.getTraineeByUsername(nino, nino.username()));
            System.out.println("active after switch: " + gym.switchTraineeActivation(nino));
            System.out.println("can log in while deactivated: " + gym.traineeCredentialsMatch(nino));
            System.out.println("active after switching back: " + gym.switchTraineeActivation(nino));
            gym.changeTraineePassword(nino, "newPassword1");
            Credentials changed = new Credentials(nino.username(), "newPassword1");
            System.out.println("old password still works: " + gym.traineeCredentialsMatch(nino));
            System.out.println("new password works: " + gym.traineeCredentialsMatch(changed));

            heading("Deleting the trainee");
            gym.deleteTrainee(changed, changed.username());
            System.out.println("can still log in: " + gym.traineeCredentialsMatch(changed));
            System.out.println("trainer trainings left: "
                    + gym.getTrainerTrainings(levan, levan.username(),
                    TrainerTrainingCriteria.none()).size());
        }
    }

    private static void heading(String text) {
        System.out.println();
        System.out.println("== " + text + " ==");
    }
}
