package com.example.hexagonal.modules.payment.adapters.outbound.jpa.mapper;

import com.example.hexagonal.modules.payment.adapters.outbound.jpa.entity.PaymentJpaEntity;
import com.example.hexagonal.modules.payment.domain.Payment;

public class PaymentJpaMapper {

    public PaymentJpaEntity toEntity(Payment payment) {
        PaymentJpaEntity entity = new PaymentJpaEntity();
        entity.setId(payment.id());
        entity.setUserId(payment.userId());
        entity.setAmount(payment.amount());
        entity.setDescription(payment.description());
        entity.setCreatedAt(payment.createdAt());
        return entity;
    }

    public Payment toDomain(PaymentJpaEntity entity) {
        return new Payment(
                entity.getId(),
                entity.getUserId(),
                entity.getAmount(),
                entity.getDescription(),
                entity.getCreatedAt()
        );
    }
}
