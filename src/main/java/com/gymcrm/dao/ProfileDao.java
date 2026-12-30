package com.gymcrm.dao;

import com.gymcrm.model.User;

import java.util.Optional;

/** What profile management needs from a user DAO: nothing more. */
public interface ProfileDao<T extends User> {

    T save(T profile);

    Optional<T> findById(Long id);
}
