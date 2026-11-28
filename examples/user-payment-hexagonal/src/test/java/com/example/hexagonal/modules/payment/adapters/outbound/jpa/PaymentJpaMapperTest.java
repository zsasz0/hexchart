package com.example.hexagonal.modules.payment.adapters.outbound.jpa;

import com.example.hexagonal.modules.payment.adapters.outbound.jpa.entity.PaymentJpaEntity;
import com.example.hexagonal.modules.payment.adapters.outbound.jpa.mapper.PaymentJpaMapper;
import com.example.hexagonal.modules.payment.domain.Payment;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PaymentJpaMapperTest {

    @Test
    void roundTripKeepsEveryField() {
        PaymentJpaMapper mapper = new PaymentJpaMapper();
        Payment original = Payment.create(UUID.randomUUID(), new BigDecimal("12.34"), "Plan");

        PaymentJpaEntity entity = mapper.toEntity(original);

        assertEquals(original.userId(), entity.getUserId());
        assertEquals(original, mapper.toDomain(entity));
    }
}
