package com.gymcrm.dao;

import com.gymcrm.model.Identifiable;
import com.gymcrm.storage.EntityStorage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Optional;

public abstract class AbstractMapDao<T extends Identifiable> implements Dao<T> {

    private static final Logger log = LoggerFactory.getLogger(AbstractMapDao.class);

    private EntityStorage<T> storage;

    protected void bindStorage(EntityStorage<T> storage) {
        this.storage = storage;
    }

    @Override
    public T save(T entity) {
        T saved = storage.save(entity);
        log.debug("Saved into '{}': id={}", storage.getNamespace(), saved.getId());
        return saved;
    }

    @Override
    public Optional<T> findById(Long id) {
        log.debug("Looking up '{}' by id={}", storage.getNamespace(), id);
        return storage.findById(id);
    }

    @Override
    public List<T> findAll() {
        log.trace("Listing all from '{}'", storage.getNamespace());
        return storage.findAll();
    }

    @Override
    public boolean deleteById(Long id) {
        boolean removed = storage.deleteById(id);
        log.debug("Delete from '{}' id={} -> {}", storage.getNamespace(), id, removed);
        return removed;
    }
}
