package com.example.hexagonal.modules.payment.application;

import com.example.hexagonal.modules.payment.domain.Payment;
import com.example.hexagonal.modules.payment.domain.UserMonthlyPayments;
import com.example.hexagonal.modules.payment.domain.UserSummary;
import com.example.hexagonal.modules.payment.out_ports.PaymentStorePort;
import com.example.hexagonal.modules.payment.out_ports.UserProfilePort;
import com.example.hexagonal.modules.payment.out_ports.UserProfilePort.UserProfileLookup;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class UserPaymentsServiceTest {

    private static final Clock NOW = Clock.fixed(Instant.parse("2026-11-22T10:00:00Z"), ZoneOffset.UTC);
    private static final UUID USER = UUID.randomUUID();
    private static final UserSummary ADA = new UserSummary(USER, "Ada Lovelace", "ada@example.com");

    private static Payment payment(UUID userId, String amount, String createdAt) {
        return new Payment(UUID.randomUUID(), userId, new BigDecimal(amount), "p", Instant.parse(createdAt));
    }

    @Test
    void keepsOnlyThisMonthsPaymentsAndSumsThem() {
        FakeStore store = new FakeStore(
                payment(USER, "10.00", "2026-11-01T00:00:00Z"),   // first instant of the month: in
                payment(USER, "5.50", "2026-11-22T09:00:00Z"),    // in
                payment(USER, "99.00", "2026-10-31T23:59:59Z"),   // last second of October: out
                payment(USER, "77.00", "2026-12-01T00:00:00Z"),   // first instant of December: out
                payment(UUID.randomUUID(), "1000.00", "2026-11-10T00:00:00Z")); // someone else: out
        UserPaymentsService service = new UserPaymentsService(store, id -> UserProfileLookup.found(ADA), NOW);

        UserMonthlyPayments result = service.getForCurrentMonth(USER);

        assertEquals(YearMonth.of(2026, 11), result.month());
        assertEquals(ADA, result.user());
        assertEquals(2, result.paymentCount());
        assertEquals(0, new BigDecimal("15.50").compareTo(result.totalAmount()));
    }

    @Test
    void listsLatestPaymentFirst() {
        FakeStore store = new FakeStore(
                payment(USER, "1.00", "2026-11-02T00:00:00Z"),
                payment(USER, "2.00", "2026-11-20T00:00:00Z"));
        UserPaymentsService service = new UserPaymentsService(store, id -> UserProfileLookup.found(ADA), NOW);

        List<Payment> payments = service.getForCurrentMonth(USER).payments();

        assertEquals(0, new BigDecimal("2.00").compareTo(payments.get(0).amount()));
    }

    @Test
    void anotherMonthCanBeRequested() {
        FakeStore store = new FakeStore(
                payment(USER, "99.00", "2026-10-15T00:00:00Z"),
                payment(USER, "1.00", "2026-11-15T00:00:00Z"));
        UserPaymentsService service = new UserPaymentsService(store, id -> UserProfileLookup.found(ADA), NOW);

        UserMonthlyPayments result = service.getForMonth(USER, YearMonth.of(2026, 10));

        assertEquals(1, result.paymentCount());
        assertEquals(0, new BigDecimal("99.00").compareTo(result.totalAmount()));
    }

    @Test
    void userWithoutPaymentsThisMonthGetsEmptyListAndZeroTotal() {
        UserPaymentsService service = new UserPaymentsService(new FakeStore(), id -> UserProfileLookup.found(ADA), NOW);

        UserMonthlyPayments result = service.getForCurrentMonth(USER);

        assertEquals(0, result.paymentCount());
        assertEquals(0, BigDecimal.ZERO.compareTo(result.totalAmount()));
    }

    @Test
    void unknownUserIsNotAnEmptyResult() {
        FakeStore store = new FakeStore(payment(USER, "10.00", "2026-11-05T00:00:00Z"));
        UserPaymentsService service = new UserPaymentsService(store, id -> UserProfileLookup.notFound(), NOW);

        assertThrows(UnknownUserForPaymentException.class, () -> service.getForCurrentMonth(USER));
        assertEquals(0, store.reads, "payments must not be read for an unknown user");
    }

    @Test
    void unavailableUserSideIsReportedAsUnavailable() {
        UserPaymentsService service = new UserPaymentsService(new FakeStore(), id -> UserProfileLookup.unavailable(), NOW);

        assertThrows(UserUnavailableException.class, () -> service.getForCurrentMonth(USER));
    }

    private static final class FakeStore implements PaymentStorePort {
        private final List<Payment> payments = new ArrayList<>();
        private int reads;

        FakeStore(Payment... initial) { payments.addAll(List.of(initial)); }

        @Override public Payment save(Payment payment) { payments.add(payment); return payment; }
        @Override public Optional<Payment> findById(UUID id) {
            return payments.stream().filter(p -> p.id().equals(id)).findFirst();
        }
        @Override public List<Payment> findByUserId(UUID userId) {
            reads++;
            return payments.stream().filter(p -> p.userId().equals(userId)).toList();
        }
    }
}
