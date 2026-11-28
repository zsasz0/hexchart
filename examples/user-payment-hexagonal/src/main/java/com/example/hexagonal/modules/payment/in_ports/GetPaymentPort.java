package com.example.hexagonal.modules.payment.in_ports;

import com.example.hexagonal.modules.payment.domain.Payment;
import java.util.Optional;
import java.util.UUID;

public interface GetPaymentPort {
    Optional<Payment> getPayment(UUID paymentId);
}
