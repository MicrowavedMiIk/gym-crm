package com.gymcrm.config;

import com.gymcrm.model.Trainee;
import com.gymcrm.model.Trainer;
import com.gymcrm.model.Training;
import com.gymcrm.storage.EntityStorage;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class StorageConfig {

    @Bean
    public EntityStorage<Trainee> traineeStorage() {
        return new EntityStorage<>("trainees", Trainee.class, Trainee::copy);
    }

    @Bean
    public EntityStorage<Trainer> trainerStorage() {
        return new EntityStorage<>("trainers", Trainer.class, Trainer::copy);
    }

    @Bean
    public EntityStorage<Training> trainingStorage() {
        return new EntityStorage<>("trainings", Training.class, Training::copy);
    }
}
