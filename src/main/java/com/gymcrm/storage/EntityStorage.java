package com.gymcrm.storage;

import com.gymcrm.model.Identifiable;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * In-memory map for one entity type. Callers only ever get copies, so the models
 * need no copying code of their own.
 */
@Slf4j
public class EntityStorage<T extends Identifiable> {

    @Getter
    private final String namespace;
    @Getter
    private final Class<T> entityType;
    private final Supplier<T> factory;
    private final Map<Long, T> data = new ConcurrentHashMap<>();
    private final AtomicLong sequence = new AtomicLong();

    public EntityStorage(String namespace, Class<T> entityType, Supplier<T> factory) {
        this.namespace = namespace;
        this.entityType = entityType;
        this.factory = factory;
    }

    public T save(T entity) {
        if (entity.getId() == null) {
            entity.setId(sequence.incrementAndGet());
        } else {
            sequence.accumulateAndGet(entity.getId(), Math::max);
        }
        data.put(entity.getId(), copy(entity));
        log.debug("Saved into '{}': id={}", namespace, entity.getId());
        return entity;
    }

    public Optional<T> findById(Long id) {
        log.debug("Looking up '{}' by id={}", namespace, id);
        if (id == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(data.get(id)).map(this::copy);
    }

    public List<T> findAll() {
        log.trace("Listing all from '{}'", namespace);
        return data.values().stream()
                .sorted(Comparator.comparing(Identifiable::getId))
                .map(this::copy)
                .toList();
    }

    public boolean deleteById(Long id) {
        boolean removed = id != null && data.remove(id) != null;
        log.debug("Delete from '{}' id={} -> {}", namespace, id, removed);
        return removed;
    }

    /** Checks the stored records in place, without copying them. */
    public boolean anyMatch(Predicate<? super T> condition) {
        return data.values().stream().anyMatch(condition);
    }

    public int size() {
        return data.size();
    }

    // A shallow copy is enough: every model field holds an immutable value.
    private T copy(T source) {
        T target = factory.get();
        BeanUtils.copyProperties(source, target);
        return target;
    }
}
