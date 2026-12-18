package com.gymcrm;

import com.gymcrm.model.Trainee;
import com.gymcrm.model.Trainer;
import com.gymcrm.model.TrainingType;
import com.gymcrm.model.User;

import java.lang.reflect.Field;

public final class TestData {

    private TestData() {
    }

    public static User user(String username, String firstName, String lastName) {
        User user = new User();
        user.setUsername(username);
        user.setFirstName(firstName);
        user.setLastName(lastName);
        user.setPassword("stored-hash");
        return user;
    }

    public static Trainee trainee(long id, String username) {
        Trainee trainee = new Trainee();
        trainee.setUser(user(username, "Nino", "Beridze"));
        assignId(trainee, id);
        return trainee;
    }

    public static Trainer trainer(long id, String username, String specialization) {
        Trainer trainer = new Trainer();
        trainer.setUser(user(username, "Levan", "Kapanadze"));
        trainer.setSpecialization(trainingType(specialization));
        assignId(trainer, id);
        return trainer;
    }

    public static TrainingType trainingType(String name) {
        return new TrainingType(name);
    }

    private static void assignId(Object entity, long id) {
        try {
            Field field = entity.getClass().getDeclaredField("id");
            field.setAccessible(true);
            field.set(entity, id);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }
}
