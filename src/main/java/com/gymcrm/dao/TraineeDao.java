package com.gymcrm.dao;

import com.gymcrm.model.Trainee;
import com.gymcrm.storage.EntityStorage;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Repository;

@Repository
public class TraineeDao extends AbstractUserDao<Trainee> {

    @Autowired
    public void setStorage(@Qualifier("traineeStorage") EntityStorage<Trainee> storage) {
        bindStorage(storage);
    }
}
