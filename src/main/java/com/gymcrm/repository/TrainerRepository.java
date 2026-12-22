package com.gymcrm.repository;

import com.gymcrm.model.Trainer;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public class TrainerRepository {

    @PersistenceContext
    private EntityManager em;

    public Trainer save(Trainer trainer) {
        em.persist(trainer);
        return trainer;
    }

    public Optional<Trainer> findByUsername(String username) {
        List<Trainer> found = em
                .createQuery("select t from Trainer t join fetch t.user u join fetch t.specialization "
                        + "where u.username = :username", Trainer.class)
                .setParameter("username", username)
                .getResultList();
        return found.stream().findFirst();
    }

    public List<Trainer> findByUsernames(Collection<String> usernames) {
        return em.createQuery(
                        "select t from Trainer t join fetch t.user u join fetch t.specialization "
                                + "where u.username in (:usernames) order by t.id",
                        Trainer.class)
                .setParameter("usernames", usernames)
                .getResultList();
    }

    public List<Trainer> findNotAssignedTo(Long traineeId) {
        return em.createQuery(
                        "select t from Trainer t join fetch t.user u join fetch t.specialization "
                                + "where u.active = true and t.id not in (select tr.id from Trainee te join te.trainers tr "
                                + "where te.id = :traineeId) order by t.id",
                        Trainer.class)
                .setParameter("traineeId", traineeId)
                .getResultList();
    }
}
