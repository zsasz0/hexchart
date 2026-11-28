package com.example.hexagonal.modules.payment.in_ports;

import com.example.hexagonal.modules.payment.domain.Payment;
import java.util.List;
import java.util.UUID;

public interface GetPaymentsForUserPort {
    List<Payment> getPaymentsForUser(UUID userId);
}
