package com.example.hexagonal.modules.payment.adapters.inbound.rest;

import com.example.hexagonal.modules.payment.adapters.inbound.rest.dto.UserPaymentsResponse;
import com.example.hexagonal.modules.payment.domain.UserMonthlyPayments;
import com.example.hexagonal.modules.payment.in_ports.GetUserMonthlyPaymentsPort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.YearMonth;
import java.util.UUID;

/** REST driving adapter: "a user with this month's payments". Owned by the Payment hexagon. */
@RestController
@RequestMapping("/api/users/{userId}/payments")
public class UserPaymentsController {

    private final GetUserMonthlyPaymentsPort monthlyPaymentsPort;

    public UserPaymentsController(GetUserMonthlyPaymentsPort monthlyPaymentsPort) {
        this.monthlyPaymentsPort = monthlyPaymentsPort;
    }

    /** month is optional (yyyy-MM); without it the current month is used. */
    @GetMapping("/monthly")
    public UserPaymentsResponse monthly(
            @PathVariable UUID userId,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM") YearMonth month) {
        UserMonthlyPayments result = month == null
                ? monthlyPaymentsPort.getForCurrentMonth(userId)
                : monthlyPaymentsPort.getForMonth(userId, month);
        return UserPaymentsResponse.from(result);
    }
}
