package com.gymcrm.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDate;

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

    static void requireNotInFuture(LocalDate date, String field) {
        if (date != null && date.isAfter(LocalDate.now())) {
            log.warn("Validation failed: {} is in the future", field);
            throw new IllegalArgumentException(field + " must not be in the future");
        }
    }

    static void requireValidRange(LocalDate from, LocalDate to) {
        if (from != null && to != null && from.isAfter(to)) {
            log.warn("Validation failed: date range starts after it ends");
            throw new IllegalArgumentException("'from' date must not be after 'to' date");
        }
    }
}
