package com.example.hexagonal.modules.payment.adapters.outbound.jpa;

import com.example.hexagonal.modules.payment.adapters.outbound.jpa.mapper.PaymentJpaMapper;
import com.example.hexagonal.modules.payment.adapters.outbound.jpa.repository.PaymentJpaRepository;
import com.example.hexagonal.modules.payment.domain.Payment;
import com.example.hexagonal.modules.payment.out_ports.PaymentStorePort;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public class PaymentJpaAdapter implements PaymentStorePort {

    private final PaymentJpaRepository repository;
    private final PaymentJpaMapper mapper;

    public PaymentJpaAdapter(PaymentJpaRepository repository) {
        this.repository = repository;
        this.mapper = new PaymentJpaMapper();
    }

    @Override
    @Transactional
    public Payment save(Payment payment) {
        return mapper.toDomain(repository.save(mapper.toEntity(payment)));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Payment> findById(UUID paymentId) {
        return repository.findById(paymentId).map(mapper::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Payment> findByUserId(UUID userId) {
        return repository.findAllByUserIdOrderByCreatedAtDesc(userId)
                .stream()
                .map(mapper::toDomain)
                .toList();
    }
}
