package com.example.hexagonal.modules.payment.out_ports;

import com.example.hexagonal.modules.payment.domain.Payment;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Persistence contract owned by the Payment core. */
public interface PaymentStorePort {
    Payment save(Payment payment);
    Optional<Payment> findById(UUID paymentId);
    List<Payment> findByUserId(UUID userId);
}
