package com.gymcrm.repository;

import com.gymcrm.model.User;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

@Repository
public class UserRepository {

    @PersistenceContext
    private EntityManager em;

    public Optional<User> findByUsername(String username) {
        List<User> found = em.createQuery("select u from User u where u.username = :username", User.class)
                .setParameter("username", username)
                .getResultList();
        return found.stream().findFirst();
    }

    public boolean existsByUsernameIgnoreCase(String username) {
        Long count = em.createQuery("select count(u) from User u where lower(u.username) = :username", Long.class)
                .setParameter("username", username.toLowerCase(Locale.ROOT))
                .getSingleResult();
        return count > 0;
    }
}
