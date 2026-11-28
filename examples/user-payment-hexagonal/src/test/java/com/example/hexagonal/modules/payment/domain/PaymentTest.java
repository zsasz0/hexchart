package com.example.hexagonal.modules.payment.domain;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class PaymentTest {

    @Test
    void trimsDescription() {
        Payment p = Payment.create(UUID.randomUUID(), new BigDecimal("5.00"), "  Plan  ");
        assertEquals("Plan", p.description());
    }

    @Test
    void rejectsNonPositiveAmount() {
        assertThrows(IllegalArgumentException.class,
                () -> Payment.create(UUID.randomUUID(), BigDecimal.ZERO, "x"));
    }

    @Test
    void rejectsBlankDescription() {
        assertThrows(IllegalArgumentException.class,
                () -> Payment.create(UUID.randomUUID(), BigDecimal.ONE, "  "));
    }
}
