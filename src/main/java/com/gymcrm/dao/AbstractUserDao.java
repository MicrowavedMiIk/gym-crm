package com.gymcrm.dao;

import com.gymcrm.model.User;

public abstract class AbstractUserDao<T extends User> extends AbstractMapDao<T> implements UsernameLookup {

    @Override
    public boolean existsByUsername(String username) {
        return findAll().stream().anyMatch(user -> username.equalsIgnoreCase(user.getUsername()));
    }
}
