package com.gymcrm.dao;

import com.gymcrm.model.Trainer;
import com.gymcrm.storage.EntityStorage;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class TrainerDao implements ProfileDao<Trainer>, UsernameLookup {

    private final EntityStorage<Trainer> storage;

    @Override
    public Trainer save(Trainer trainer) {
        return storage.save(trainer);
    }

    @Override
    public Optional<Trainer> findById(Long id) {
        return storage.findById(id);
    }

    public List<Trainer> findAll() {
        return storage.findAll();
    }

    @Override
    public boolean existsByUsername(String username) {
        return storage.anyMatch(user -> username.equalsIgnoreCase(user.getUsername()));
    }
}
