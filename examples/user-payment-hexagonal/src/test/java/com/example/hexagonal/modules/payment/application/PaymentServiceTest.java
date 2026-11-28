package com.example.hexagonal.modules.payment.application;

import com.example.hexagonal.modules.payment.domain.Payment;
import com.example.hexagonal.modules.payment.out_ports.PaymentStorePort;
import com.example.hexagonal.modules.payment.out_ports.UserReferencePort;
import com.example.hexagonal.modules.payment.out_ports.UserReferencePort.UserLookupStatus;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class PaymentServiceTest {

    @Test
    void createsPaymentWhenUserExists() {
        FakePaymentStore store = new FakePaymentStore();
        PaymentService service = new PaymentService(store, id -> UserLookupStatus.EXISTS);
        UUID userId = UUID.randomUUID();

        Payment result = service.createPayment(userId, new BigDecimal("42.50"), "Course subscription");

        assertEquals(userId, result.userId());
        assertEquals(1, store.payments.size());
    }

    @Test
    void refusesToCreatePaymentWhenUserDoesNotExist() {
        FakePaymentStore store = new FakePaymentStore();
        PaymentService service = new PaymentService(store, id -> UserLookupStatus.NOT_FOUND);

        assertThrows(UnknownUserForPaymentException.class, () ->
                service.createPayment(UUID.randomUUID(), new BigDecimal("10.00"), "Test"));
        assertTrue(store.payments.isEmpty());
    }

    @Test
    void reportsUnavailableUserLookupInsteadOfTreatingItAsMissingUser() {
        FakePaymentStore store = new FakePaymentStore();
        PaymentService service = new PaymentService(store, id -> UserLookupStatus.UNAVAILABLE);

        assertThrows(UserUnavailableException.class, () ->
                service.createPayment(UUID.randomUUID(), new BigDecimal("10.00"), "Test"));
        assertTrue(store.payments.isEmpty());
    }

    @Test
    void validatesOwnDataBeforeAskingTheUserModule() {
        FakePaymentStore store = new FakePaymentStore();
        int[] calls = {0};
        UserReferencePort counting = id -> { calls[0]++; return UserLookupStatus.EXISTS; };
        PaymentService service = new PaymentService(store, counting);

        assertThrows(IllegalArgumentException.class, () ->
                service.createPayment(UUID.randomUUID(), new BigDecimal("-1"), "Test"));
        assertEquals(0, calls[0]);
        assertTrue(store.payments.isEmpty());
    }

    @Test
    void listsPaymentsOfOneUserOnly() {
        FakePaymentStore store = new FakePaymentStore();
        PaymentService service = new PaymentService(store, id -> UserLookupStatus.EXISTS);
        UUID a = UUID.randomUUID();
        UUID b = UUID.randomUUID();
        service.createPayment(a, new BigDecimal("1.00"), "a1");
        service.createPayment(b, new BigDecimal("2.00"), "b1");

        List<Payment> result = service.getPaymentsForUser(a);

        assertEquals(1, result.size());
        assertEquals(a, result.get(0).userId());
    }

    private static final class FakePaymentStore implements PaymentStorePort {
        private final List<Payment> payments = new ArrayList<>();

        @Override
        public Payment save(Payment payment) {
            payments.add(payment);
            return payment;
        }

        @Override
        public Optional<Payment> findById(UUID paymentId) {
            return payments.stream().filter(p -> p.id().equals(paymentId)).findFirst();
        }

        @Override
        public List<Payment> findByUserId(UUID userId) {
            return payments.stream().filter(p -> p.userId().equals(userId)).toList();
        }
    }
}
