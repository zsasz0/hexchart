package com.example.hexagonal.modules.payment.application;

import com.example.hexagonal.modules.payment.domain.Payment;
import com.example.hexagonal.modules.payment.in_ports.CreatePaymentPort;
import com.example.hexagonal.modules.payment.in_ports.GetPaymentPort;
import com.example.hexagonal.modules.payment.in_ports.GetPaymentsForUserPort;
import com.example.hexagonal.modules.payment.out_ports.PaymentStorePort;
import com.example.hexagonal.modules.payment.out_ports.UserReferencePort;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Implements Payment inbound ports and depends only on Payment-owned outbound ports.
 * Payment owns the user association (Payment.userId); User keeps no payment list,
 * so there is no second write to another module and nothing to compensate.
 */
public final class PaymentService implements
        CreatePaymentPort, GetPaymentPort, GetPaymentsForUserPort {

    private final PaymentStorePort paymentStore;
    private final UserReferencePort userReference;

    public PaymentService(PaymentStorePort paymentStore, UserReferencePort userReference) {
        this.paymentStore = paymentStore;
        this.userReference = userReference;
    }

    @Override
    public Payment createPayment(UUID userId, BigDecimal amount, String description) {
        // Build (and so validate) our own data before asking another module anything.
        Payment payment = Payment.create(userId, amount, description);

        switch (userReference.checkUser(userId)) {
            case NOT_FOUND -> throw new UnknownUserForPaymentException();
            case UNAVAILABLE -> throw new UserUnavailableException();
            case EXISTS -> { /* continue */ }
        }

        return paymentStore.save(payment);
    }

    @Override
    public Optional<Payment> getPayment(UUID paymentId) {
        return paymentStore.findById(paymentId);
    }

    @Override
    public List<Payment> getPaymentsForUser(UUID userId) {
        return paymentStore.findByUserId(userId);
    }
}
