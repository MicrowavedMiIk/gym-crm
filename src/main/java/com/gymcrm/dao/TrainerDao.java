package com.gymcrm.dao;

import com.gymcrm.model.Trainer;
import com.gymcrm.storage.EntityStorage;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Repository;

@Repository
public class TrainerDao extends AbstractUserDao<Trainer> {

    @Autowired
    public void setStorage(@Qualifier("trainerStorage") EntityStorage<Trainer> storage) {
        bindStorage(storage);
    }
}
