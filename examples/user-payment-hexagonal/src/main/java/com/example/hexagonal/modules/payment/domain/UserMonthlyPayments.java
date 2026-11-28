package com.example.hexagonal.modules.payment.domain;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;
import java.util.Objects;

/** Read model: one user's identity (as Payment sees it) plus that user's payments in one month. */
public record UserMonthlyPayments(UserSummary user, YearMonth month, List<Payment> payments, BigDecimal totalAmount) {
    public UserMonthlyPayments {
        Objects.requireNonNull(user, "User is required");
        Objects.requireNonNull(month, "Month is required");
        Objects.requireNonNull(totalAmount, "Total is required");
        payments = List.copyOf(payments);
    }

    public int paymentCount() {
        return payments.size();
    }
}
