package com.gymcrm.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

final class Validation {

    private static final Logger log = LoggerFactory.getLogger(Validation.class);

    private Validation() {
    }

    static String requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            log.warn("Validation failed: {} must not be blank", field);
            throw new IllegalArgumentException(field + " must not be blank");
        }
        return value.trim();
    }

    static <T> T requireNonNull(T value, String field) {
        if (value == null) {
            log.warn("Validation failed: {} must not be null", field);
            throw new IllegalArgumentException(field + " must not be null");
        }
        return value;
    }
}
