package com.example.hexagonal.modules.payment.in_ports;

import com.example.hexagonal.modules.payment.domain.Payment;
import java.math.BigDecimal;
import java.util.UUID;

public interface CreatePaymentPort {
    Payment createPayment(UUID userId, BigDecimal amount, String description);
}
