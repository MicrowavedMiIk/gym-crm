package com.gymcrm.exception;

public class EntityNotFoundException extends RuntimeException {

    public EntityNotFoundException(String entity, String key) {
        super(entity + " '" + key + "' was not found");
    }
}
