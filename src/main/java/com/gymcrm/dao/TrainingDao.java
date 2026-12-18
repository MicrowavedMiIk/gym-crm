package com.gymcrm.dao;

import com.gymcrm.model.Training;
import com.gymcrm.storage.EntityStorage;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Repository;

@Repository
public class TrainingDao extends AbstractMapDao<Training> {

    @Autowired
    public void setStorage(@Qualifier("trainingStorage") EntityStorage<Training> storage) {
        bindStorage(storage);
    }
}
