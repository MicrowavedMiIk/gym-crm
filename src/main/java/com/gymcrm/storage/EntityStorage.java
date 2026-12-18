package com.gymcrm.storage;

import com.gymcrm.model.Identifiable;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.UnaryOperator;

public class EntityStorage<T extends Identifiable> {

    private final String namespace;
    private final Class<T> entityType;
    private final UnaryOperator<T> copier;
    private final Map<Long, T> data = new ConcurrentHashMap<>();
    private final AtomicLong sequence = new AtomicLong();

    public EntityStorage(String namespace, Class<T> entityType, UnaryOperator<T> copier) {
        this.namespace = namespace;
        this.entityType = entityType;
        this.copier = copier;
    }

    public T save(T entity) {
        if (entity.getId() == null) {
            entity.setId(sequence.incrementAndGet());
        } else {
            sequence.accumulateAndGet(entity.getId(), Math::max);
        }
        data.put(entity.getId(), copier.apply(entity));
        return entity;
    }

    public Optional<T> findById(Long id) {
        if (id == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(data.get(id)).map(copier);
    }

    public List<T> findAll() {
        return data.values().stream()
                .sorted(Comparator.comparing(Identifiable::getId))
                .map(copier)
                .toList();
    }

    public boolean deleteById(Long id) {
        return id != null && data.remove(id) != null;
    }

    public int size() {
        return data.size();
    }

    public String getNamespace() {
        return namespace;
    }

    public Class<T> getEntityType() {
        return entityType;
    }
}
