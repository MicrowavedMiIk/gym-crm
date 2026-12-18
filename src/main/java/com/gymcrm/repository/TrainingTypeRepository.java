package com.gymcrm.repository;

import com.gymcrm.model.TrainingType;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

@Repository
public class TrainingTypeRepository {

    @PersistenceContext
    private EntityManager em;

    public Optional<TrainingType> findByName(String name) {
        List<TrainingType> found = em
                .createQuery("select t from TrainingType t where lower(t.name) = :name", TrainingType.class)
                .setParameter("name", name.toLowerCase(Locale.ROOT))
                .getResultList();
        return found.stream().findFirst();
    }

    public List<TrainingType> findAll() {
        return em.createQuery("select t from TrainingType t order by t.id", TrainingType.class).getResultList();
    }
}
