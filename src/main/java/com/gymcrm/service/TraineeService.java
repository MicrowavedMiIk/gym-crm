package com.gymcrm.service;

import com.gymcrm.dao.TraineeDao;
import com.gymcrm.model.Trainee;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Service
public class TraineeService extends AbstractUserService<Trainee> {

    private static final String LABEL = "Trainee";
    private static final Logger log = LoggerFactory.getLogger(TraineeService.class);

    private TraineeDao traineeDao;

    @Autowired
    public void setTraineeDao(TraineeDao traineeDao) {
        this.traineeDao = traineeDao;
    }

    public Trainee create(String firstName, String lastName, LocalDate dateOfBirth, String address) {
        log.debug("Creating trainee");
        Trainee trainee = new Trainee();
        trainee.setFirstName(Validation.requireText(firstName, "First name"));
        trainee.setLastName(Validation.requireText(lastName, "Last name"));
        trainee.setDateOfBirth(dateOfBirth);
        trainee.setAddress(address);
        register(trainee, traineeDao);
        log.info("Created trainee id={}", trainee.getUserId());
        return trainee;
    }

    public Trainee update(Trainee profile) {
        Trainee saved = saveChanges(profile, traineeDao, LABEL);
        log.info("Updated trainee id={}", saved.getUserId());
        return saved;
    }

    public void delete(Long id) {
        requireExisting(id, traineeDao, LABEL);
        traineeDao.deleteById(id);
        log.info("Deleted trainee id={}", id);
    }

    public Optional<Trainee> findById(Long id) {
        log.debug("Selecting trainee id={}", id);
        return traineeDao.findById(id);
    }

    public List<Trainee> findAll() {
        log.debug("Selecting all trainees");
        return traineeDao.findAll();
    }
}
