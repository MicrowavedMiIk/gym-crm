package com.gymcrm.storage;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.gymcrm.model.Identifiable;
import com.gymcrm.model.Training;
import com.gymcrm.model.User;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.BeanInitializationException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.core.io.DefaultResourceLoader;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;

@Component
public class StorageDataLoader implements BeanPostProcessor {

    private static final Logger log = LoggerFactory.getLogger(StorageDataLoader.class);

    private final JsonMapper mapper = JsonMapper.builder()
            .addModule(new JavaTimeModule())
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
            .build();
    private final DefaultResourceLoader resourceLoader = new DefaultResourceLoader();

    private String initFile;
    private JsonNode root;

    @Value("${storage.init.file}")
    public void setInitFile(String initFile) {
        this.initFile = initFile;
    }

    @Override
    public Object postProcessAfterInitialization(Object bean, String beanName) {
        if (bean instanceof EntityStorage<?> storage) {
            log.debug("Initialising storage bean '{}'", beanName);
            populate(storage);
        }
        return bean;
    }

    private <T extends Identifiable> void populate(EntityStorage<T> storage) {
        String namespace = storage.getNamespace();
        JsonNode section = readRoot().path(namespace);
        if (!section.isArray()) {
            log.error("Seed file has no array named '{}'", namespace);
            throw new BeanInitializationException("Seed file must contain an array named '" + namespace + "'");
        }
        try {
            for (JsonNode node : section) {
                T entity = mapper.treeToValue(node, storage.getEntityType());
                requireValid(entity, namespace);
                if (storage.findById(entity.getId()).isPresent()) {
                    throw new BeanInitializationException(
                            "Duplicate id " + entity.getId() + " in seed section '" + namespace + "'");
                }
                storage.save(entity);
            }
        } catch (IOException e) {
            log.error("Cannot parse seed data for '{}'", namespace, e);
            throw new BeanInitializationException("Cannot parse seed data for '" + namespace + "'", e);
        }
        log.info("Storage '{}' initialised with {} record(s)", namespace, storage.size());
    }

    private void requireValid(Identifiable entity, String namespace) {
        boolean valid = entity != null && entity.getId() != null;
        if (valid && entity instanceof User user) {
            valid = !isBlank(user.getFirstName()) && !isBlank(user.getLastName()) && !isBlank(user.getUsername());
        }
        if (valid && entity instanceof Training training) {
            valid = training.getTraineeId() != null && training.getTrainerId() != null;
        }
        if (!valid) {
            log.error("Invalid record in seed section '{}'", namespace);
            throw new BeanInitializationException("Invalid record in seed section '" + namespace + "'");
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private synchronized JsonNode readRoot() {
        if (root == null) {
            Resource resource = resourceLoader.getResource(initFile);
            if (!resource.exists()) {
                log.error("Storage init file not found: {}", initFile);
                throw new BeanInitializationException("Storage init file not found: " + initFile);
            }
            try (InputStream in = resource.getInputStream()) {
                root = mapper.readTree(in);
            } catch (IOException e) {
                log.error("Cannot read storage init file: {}", initFile, e);
                throw new BeanInitializationException("Cannot read storage init file: " + initFile, e);
            }
            if (!root.isObject()) {
                root = null;
                throw new BeanInitializationException("Storage init file must contain a JSON object: " + initFile);
            }
            log.info("Loaded storage seed file {}", initFile);
        }
        return root;
    }
}
