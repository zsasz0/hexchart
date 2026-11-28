package com.example.hexagonal.modules.payment.application;

import com.example.hexagonal.modules.payment.domain.Payment;
import com.example.hexagonal.modules.payment.domain.UserMonthlyPayments;
import com.example.hexagonal.modules.payment.domain.UserSummary;
import com.example.hexagonal.modules.payment.in_ports.GetUserMonthlyPaymentsPort;
import com.example.hexagonal.modules.payment.out_ports.PaymentStorePort;
import com.example.hexagonal.modules.payment.out_ports.UserProfilePort;
import com.example.hexagonal.modules.payment.out_ports.UserProfilePort.UserProfileLookup;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * "User with this month's payments". Payment owns the payments and asks its own
 * UserProfilePort for the user's identity. It knows no HTTP and no User classes.
 * The month boundary uses the injected Clock, so tests do not depend on today's date.
 */
public final class UserPaymentsService implements GetUserMonthlyPaymentsPort {
    private final PaymentStorePort paymentStore;
    private final UserProfilePort userProfile;
    private final Clock clock;

    public UserPaymentsService(PaymentStorePort paymentStore, UserProfilePort userProfile, Clock clock) {
        this.paymentStore = paymentStore;
        this.userProfile = userProfile;
        this.clock = clock;
    }

    @Override
    public UserMonthlyPayments getForCurrentMonth(UUID userId) {
        return getForMonth(userId, YearMonth.now(clock));
    }

    @Override
    public UserMonthlyPayments getForMonth(UUID userId, YearMonth month) {
        Objects.requireNonNull(userId, "User id is required");
        Objects.requireNonNull(month, "Month is required");

        // Identity first: an unknown user is a 404, not an empty list.
        UserSummary user = requireUser(userId);

        ZoneId zone = clock.getZone();
        List<Payment> inMonth = paymentStore.findByUserId(userId).stream()
                .filter(payment -> YearMonth.from(payment.createdAt().atZone(zone)).equals(month))
                .sorted(Comparator.comparing(Payment::createdAt).reversed())
                .toList();
        BigDecimal total = inMonth.stream().map(Payment::amount).reduce(BigDecimal.ZERO, BigDecimal::add);

        return new UserMonthlyPayments(user, month, inMonth, total);
    }

    private UserSummary requireUser(UUID userId) {
        UserProfileLookup lookup = userProfile.findUser(userId);
        return switch (lookup.status()) {
            case NOT_FOUND -> throw new UnknownUserForPaymentException();
            case UNAVAILABLE -> throw new UserUnavailableException();
            case FOUND -> lookup.user();
        };
    }
}
