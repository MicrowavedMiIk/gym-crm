package com.gymcrm.service;

import com.gymcrm.dao.TraineeDao;
import com.gymcrm.model.Trainee;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class TraineeService {

    private static final String LABEL = "Trainee";

    private final TraineeDao traineeDao;
    private final ProfileManager profileManager;

    public Trainee create(String firstName, String lastName, LocalDate dateOfBirth, String address) {
        log.debug("Creating trainee");
        Trainee trainee = new Trainee();
        trainee.setFirstName(firstName);
        trainee.setLastName(lastName);
        trainee.setDateOfBirth(dateOfBirth);
        trainee.setAddress(address);
        profileManager.register(trainee, traineeDao);
        log.info("Created trainee id={}", trainee.getUserId());
        return trainee;
    }

    public Trainee update(Trainee profile) {
        Trainee saved = profileManager.update(profile, traineeDao, LABEL);
        log.info("Updated trainee id={}", saved.getUserId());
        return saved;
    }

    public void delete(Long id) {
        profileManager.getExisting(id, traineeDao, LABEL);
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
