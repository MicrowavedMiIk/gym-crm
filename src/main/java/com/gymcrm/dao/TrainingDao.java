package com.gymcrm.dao;

import com.gymcrm.model.Training;
import com.gymcrm.storage.EntityStorage;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class TrainingDao {

    private final EntityStorage<Training> storage;

    public Training save(Training training) {
        return storage.save(training);
    }

    public Optional<Training> findById(Long id) {
        return storage.findById(id);
    }

    public List<Training> findAll() {
        return storage.findAll();
    }
}
