package com.example.hexagonal.modules.payment.adapters.inbound.rest.dto;

import com.example.hexagonal.modules.payment.domain.Payment;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record PaymentResponse(
        UUID id,
        UUID userId,
        BigDecimal amount,
        String description,
        Instant createdAt
) {
    public static PaymentResponse from(Payment payment) {
        return new PaymentResponse(
                payment.id(), payment.userId(), payment.amount(),
                payment.description(), payment.createdAt()
        );
    }
}
