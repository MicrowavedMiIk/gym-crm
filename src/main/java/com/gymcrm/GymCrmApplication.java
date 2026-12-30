package com.gymcrm;

import com.gymcrm.config.AppConfig;
import com.gymcrm.facade.GymFacade;
import com.gymcrm.model.Trainee;
import com.gymcrm.model.Trainer;
import com.gymcrm.model.Training;
import com.gymcrm.model.TrainingType;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

import java.time.LocalDate;

public class GymCrmApplication {

    public static void main(String[] args) {
        try (AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext(AppConfig.class)) {
            GymFacade gym = context.getBean(GymFacade.class);

            heading("Data loaded from the seed file");
            System.out.printf("trainees=%d trainers=%d trainings=%d%n",
                    gym.listTrainees().size(), gym.listTrainers().size(), gym.listTrainings().size());

            heading("Usernames for people with the same name");
            Trainee firstTrainee = gym.createTrainee("Giorgi", "Beridze", LocalDate.of(1990, 5, 14),
                    "1 Agmashenebeli Ave, Tbilisi");
            Trainee secondTrainee = gym.createTrainee("Giorgi", "Beridze", LocalDate.of(1985, 1, 3),
                    "2 Kazbegi Ave, Tbilisi");
            Trainer trainer = gym.createTrainer("Giorgi", "Beridze", new TrainingType("Cardio"));
            System.out.printf("%s, %s, %s%n",
                    firstTrainee.getUsername(), secondTrainee.getUsername(), trainer.getUsername());
            System.out.println("password length: " + firstTrainee.getPassword().length());

            heading("Update and delete");
            Trainee toUpdate = gym.getTrainee(secondTrainee.getUserId()).orElseThrow();
            toUpdate.setAddress("99 New Address");
            gym.updateTrainee(toUpdate);
            System.out.println(gym.getTrainee(secondTrainee.getUserId()).orElseThrow().getAddress());
            gym.deleteTrainee(firstTrainee.getUserId());
            System.out.println("trainees left: " + gym.listTrainees().size());

            heading("Create a training");
            Training training = gym.createTraining(2L, trainer.getUserId(), "Evening Cardio",
                    new TrainingType("Cardio"), LocalDate.now().plusDays(1), 50);
            System.out.println(gym.getTraining(training.getId()).orElseThrow());

            heading("Invalid input");
            try {
                gym.createTraining(404L, 1L, "Ghost", new TrainingType("Yoga"), LocalDate.now(), 30);
            } catch (RuntimeException e) {
                System.out.println(e.getClass().getSimpleName() + ": " + e.getMessage());
            }
        }
    }

    private static void heading(String title) {
        System.out.println();
        System.out.println("== " + title);
    }
}
