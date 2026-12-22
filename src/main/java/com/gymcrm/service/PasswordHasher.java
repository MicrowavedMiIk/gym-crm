package com.gymcrm.service;

public interface PasswordHasher {

    String hash(String rawPassword);

    boolean matches(String rawPassword, String storedHash);

    default void consumeTime(String rawPassword) {
    }
}
