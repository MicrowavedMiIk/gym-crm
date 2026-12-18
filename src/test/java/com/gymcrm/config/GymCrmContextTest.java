package com.gymcrm.config;

import com.gymcrm.facade.GymFacade;
import com.gymcrm.model.Trainee;
import com.gymcrm.model.Trainer;
import com.gymcrm.model.TrainingType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.BeansException;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.core.env.MapPropertySource;

import java.time.LocalDate;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class GymCrmContextTest {

    private AnnotationConfigApplicationContext ctx;

    @BeforeEach
    void start() {
        ctx = new AnnotationConfigApplicationContext(AppConfig.class);
    }

    @AfterEach
    void stop() {
        ctx.close();
    }

    @Test
    void storagesAreSeededFromFileAtStartup() {
        GymFacade gym = ctx.getBean(GymFacade.class);
        assertEquals(2, gym.listTrainees().size());
        assertEquals(2, gym.listTrainers().size());
        assertEquals(3, gym.listTrainings().size());
        assertEquals("Yoga", gym.getTrainer(2L).orElseThrow().getSpecialization().getName());
        assertEquals(LocalDate.of(1994, 3, 12), gym.getTrainee(1L).orElseThrow().getDateOfBirth());
    }

    @Test
    void newIdsContinueAfterSeededOnes() {
        GymFacade gym = ctx.getBean(GymFacade.class);
        assertEquals(3L, gym.createTrainee("New", "Person", null, null).getUserId());
    }

    @Test
    void usernamesAreUniqueAcrossTraineesAndTrainers() {
        GymFacade gym = ctx.getBean(GymFacade.class);
        Trainee a = gym.createTrainee("Davit", "Maisuradze", null, null);
        Trainee b = gym.createTrainee("Davit", "Maisuradze", null, null);
        Trainer c = gym.createTrainer("Davit", "Maisuradze", new TrainingType("Cardio"));
        assertEquals("Davit.Maisuradze", a.getUsername());
        assertEquals("Davit.Maisuradze1", b.getUsername());
        assertEquals("Davit.Maisuradze2", c.getUsername());
        assertEquals(10, a.getPassword().length());
    }

    @Test
    void usernameOfSeededUserIsNotReused() {
        GymFacade gym = ctx.getBean(GymFacade.class);
        assertEquals("Giorgi.Beridze1", gym.createTrainee("Giorgi", "Beridze", null, null).getUsername());
    }

    @Test
    void trainingCreationUsesSeededParticipants() {
        GymFacade gym = ctx.getBean(GymFacade.class);
        var training = gym.createTraining(1L, 1L, "Extra", new TrainingType("Strength"), LocalDate.now(), 30);
        assertEquals(4L, training.getId());
    }

    @Test
    void missingSeedFileFailsFast() {
        try (var broken = new AnnotationConfigApplicationContext()) {
            broken.getEnvironment().getPropertySources()
                    .addFirst(new MapPropertySource("test", Map.of("storage.init.file", "classpath:nope.json")));
            broken.register(AppConfig.class);
            assertThrows(BeansException.class, broken::refresh);
        }
    }
}
