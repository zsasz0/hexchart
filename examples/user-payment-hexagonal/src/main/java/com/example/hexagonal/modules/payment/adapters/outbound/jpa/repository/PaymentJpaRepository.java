package com.example.hexagonal.modules.payment.adapters.outbound.jpa.repository;

import com.example.hexagonal.modules.payment.adapters.outbound.jpa.entity.PaymentJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface PaymentJpaRepository extends JpaRepository<PaymentJpaEntity, UUID> {
    List<PaymentJpaEntity> findAllByUserIdOrderByCreatedAtDesc(UUID userId);
}
