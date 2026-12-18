package com.gymcrm.repository;

import com.gymcrm.model.Trainee;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class TraineeRepository {

    @PersistenceContext
    private EntityManager em;

    public Trainee save(Trainee trainee) {
        em.persist(trainee);
        return trainee;
    }

    public Optional<Trainee> findByUsername(String username) {
        List<Trainee> found = em
                .createQuery("select t from Trainee t join fetch t.user u where u.username = :username",
                        Trainee.class)
                .setParameter("username", username)
                .getResultList();
        return found.stream().findFirst();
    }

    /** Loads the trainee together with trainers, their users and specializations in a single query. */
    public Optional<Trainee> findWithTrainersByUsername(String username) {
        List<Trainee> found = em
                .createQuery("select t from Trainee t join fetch t.user u "
                        + "left join fetch t.trainers tr left join fetch tr.user "
                        + "left join fetch tr.specialization where u.username = :username", Trainee.class)
                .setParameter("username", username)
                .getResultList();
        return found.stream().findFirst();
    }

    public List<Trainee> findByTrainerId(Long trainerId) {
        return em.createQuery(
                        "select te from Trainee te join fetch te.user u join te.trainers tr "
                                + "where tr.id = :trainerId order by te.id",
                        Trainee.class)
                .setParameter("trainerId", trainerId)
                .getResultList();
    }

    public void delete(Trainee trainee) {
        em.remove(trainee);
    }
}
