package com.example.hexagonal.modules.payment.adapters.inbound.rest.dto;

import com.example.hexagonal.modules.payment.domain.UserMonthlyPayments;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/** Response DTO of GET /api/users/{userId}/payments/monthly. Lives at the REST edge only. */
public record UserPaymentsResponse(
        UserInfo user,
        String month,
        int paymentCount,
        BigDecimal totalAmount,
        List<PaymentResponse> payments
) {
    public record UserInfo(UUID id, String name, String email) { }

    public static UserPaymentsResponse from(UserMonthlyPayments result) {
        return new UserPaymentsResponse(
                new UserInfo(result.user().id(), result.user().name(), result.user().email()),
                result.month().toString(),                        // ISO "2026-11"
                result.paymentCount(),
                result.totalAmount(),
                result.payments().stream().map(PaymentResponse::from).toList()
        );
    }
}
