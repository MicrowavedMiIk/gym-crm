package com.gymcrm.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

import java.util.Locale;

public final class TrainingType {

    private final String name;

    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public TrainingType(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Training type name must not be blank");
        }
        this.name = name.trim();
    }

    @JsonValue
    public String getName() {
        return name;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof TrainingType other && name.equalsIgnoreCase(other.name);
    }

    @Override
    public int hashCode() {
        return name.toLowerCase(Locale.ROOT).hashCode();
    }

    @Override
    public String toString() {
        return name;
    }
}
