package com.example.hexagonal.modules.user.domain;

import java.util.Objects;
import java.util.UUID;

/**
 * User aggregate. Immutable, so a consumer that receives it through a public port
 * cannot change User state. It knows nothing about payments.
 */
public record User(UUID id, String name, String email) {

    public User {
        Objects.requireNonNull(id, "User id is required");
        name = requireText(name, "User name is required");
        email = requireText(email, "User email is required");
    }

    public static User create(String name, String email) {
        return new User(UUID.randomUUID(), name, email);
    }

    private static String requireText(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(message);
        }
        return value.trim();
    }
}
