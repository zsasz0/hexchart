package com.example.hexagonal.modules.payment.in_ports;

import com.example.hexagonal.modules.payment.domain.UserMonthlyPayments;
import java.time.YearMonth;
import java.util.UUID;

public interface GetUserMonthlyPaymentsPort {
    /** The month is decided by the core's clock, so callers do not need to know "now". */
    UserMonthlyPayments getForCurrentMonth(UUID userId);

    UserMonthlyPayments getForMonth(UUID userId, YearMonth month);
}
