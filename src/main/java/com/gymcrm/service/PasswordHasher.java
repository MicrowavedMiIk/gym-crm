package com.gymcrm.service;

public interface PasswordHasher {

    String hash(String rawPassword);

    boolean matches(String rawPassword, String storedHash);

    /**
     * Spends about as much time as {@link #matches} would, without comparing anything. Used when a username does
     * not exist, so response time does not reveal which usernames are registered.
     */
    default void consumeTime(String rawPassword) {
    }
}
