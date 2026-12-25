package com.gymcrm.dao;

import com.gymcrm.model.Trainee;
import com.gymcrm.storage.EntityStorage;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class TraineeDao implements ProfileDao<Trainee>, UsernameLookup {

    private final EntityStorage<Trainee> storage;

    @Override
    public Trainee save(Trainee trainee) {
        return storage.save(trainee);
    }

    @Override
    public Optional<Trainee> findById(Long id) {
        return storage.findById(id);
    }

    public List<Trainee> findAll() {
        return storage.findAll();
    }

    public boolean deleteById(Long id) {
        return storage.deleteById(id);
    }

    @Override
    public boolean existsByUsername(String username) {
        return storage.anyMatch(user -> username.equalsIgnoreCase(user.getUsername()));
    }
}
