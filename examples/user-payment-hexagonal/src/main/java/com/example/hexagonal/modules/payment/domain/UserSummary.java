package com.example.hexagonal.modules.payment.domain;

import java.util.Objects;
import java.util.UUID;

/**
 * Payment's own, minimal view of a user: only what Payment needs to show next to payments.
 * It is NOT User's class and NOT a wire DTO. An outbound adapter builds it from whatever
 * the user side returned, so the Payment core never sees the provider's shape.
 */
public record UserSummary(UUID id, String name, String email) {
    public UserSummary {
        Objects.requireNonNull(id, "User id is required");
        if (name == null || name.isBlank()) throw new IllegalArgumentException("User name is required");
        if (email == null || email.isBlank()) throw new IllegalArgumentException("User email is required");
    }
}
