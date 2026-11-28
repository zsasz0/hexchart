package com.example.hexagonal.modules.payment.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** Payment aggregate. userId is an ID reference, not a User object. */
public record Payment(
        UUID id,
        UUID userId,
        BigDecimal amount,
        String description,
        Instant createdAt
) {
    public Payment {
        Objects.requireNonNull(id, "Payment id is required");
        Objects.requireNonNull(userId, "User id is required");
        Objects.requireNonNull(amount, "Payment amount is required");
        Objects.requireNonNull(createdAt, "Creation time is required");

        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Payment amount must be positive");
        }
        if (description == null || description.isBlank()) {
            throw new IllegalArgumentException("Payment description is required");
        }
        description = description.trim();
    }

    public static Payment create(UUID userId, BigDecimal amount, String description) {
        return new Payment(UUID.randomUUID(), userId, amount, description, Instant.now());
    }
}
