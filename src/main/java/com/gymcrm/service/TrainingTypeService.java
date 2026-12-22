package com.gymcrm.service;

import com.gymcrm.dto.Credentials;
import com.gymcrm.dto.TrainingTypeInfo;
import com.gymcrm.repository.TrainingTypeRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class TrainingTypeService {

    private static final Logger log = LoggerFactory.getLogger(TrainingTypeService.class);

    private final TrainingTypeRepository trainingTypes;
    private final AuthenticationService authentication;

    public TrainingTypeService(TrainingTypeRepository trainingTypes, AuthenticationService authentication) {
        this.trainingTypes = trainingTypes;
        this.authentication = authentication;
    }

    @Transactional(readOnly = true)
    public List<TrainingTypeInfo> findAll(Credentials credentials) {
        authentication.authenticate(credentials);
        List<TrainingTypeInfo> found = trainingTypes.findAll().stream()
                .map(type -> new TrainingTypeInfo(type.getId(), type.getName()))
                .toList();
        log.debug("Listed {} training types", found.size());
        return found;
    }
}
