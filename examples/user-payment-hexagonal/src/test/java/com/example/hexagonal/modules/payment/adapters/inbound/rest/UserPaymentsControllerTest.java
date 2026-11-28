package com.example.hexagonal.modules.payment.adapters.inbound.rest;

import com.example.hexagonal.modules.payment.application.UserPaymentsService;
import com.example.hexagonal.modules.payment.domain.Payment;
import com.example.hexagonal.modules.payment.domain.UserSummary;
import com.example.hexagonal.modules.payment.out_ports.PaymentStorePort;
import com.example.hexagonal.modules.payment.out_ports.UserProfilePort.UserProfileLookup;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Driving-adapter test: real controller and advice, core built from fakes. No database. */
class UserPaymentsControllerTest {

    private static final UUID USER = UUID.randomUUID();
    private static final Clock NOW = Clock.fixed(Instant.parse("2026-11-22T10:00:00Z"), ZoneOffset.UTC);

    private static Payment payment(String amount, String createdAt) {
        return new Payment(UUID.randomUUID(), USER, new BigDecimal(amount), "Plan", Instant.parse(createdAt));
    }

    private MockMvc mvc(UserProfileLookup lookup) {
        List<Payment> stored = List.of(
                payment("10.00", "2026-11-05T08:00:00Z"),
                payment("5.50", "2026-11-20T08:00:00Z"),
                payment("99.00", "2026-10-15T08:00:00Z"));
        PaymentStorePort store = new PaymentStorePort() {
            public Payment save(Payment p) { throw new UnsupportedOperationException(); }
            public Optional<Payment> findById(UUID id) { return Optional.empty(); }
            public List<Payment> findByUserId(UUID id) { return stored.stream().filter(p -> p.userId().equals(id)).toList(); }
        };
        UserPaymentsService service = new UserPaymentsService(store, id -> lookup, NOW);
        return MockMvcBuilders.standaloneSetup(new UserPaymentsController(service))
                .setControllerAdvice(new PaymentExceptionHandler())
                .build();
    }

    private static UserProfileLookup ada() {
        return UserProfileLookup.found(new UserSummary(USER, "Ada Lovelace", "ada@example.com"));
    }

    private static String url() { return "/api/users/" + USER + "/payments/monthly"; }

    @Test
    void defaultsToCurrentMonthAndShowsUserAndTotal() throws Exception {
        mvc(ada()).perform(get(url()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.name").value("Ada Lovelace"))
                .andExpect(jsonPath("$.user.email").value("ada@example.com"))
                .andExpect(jsonPath("$.month").value("2026-11"))
                .andExpect(jsonPath("$.paymentCount").value(2))
                .andExpect(jsonPath("$.totalAmount").value(15.5))
                .andExpect(jsonPath("$.payments.length()").value(2));
    }

    @Test
    void explicitMonthIsHonoured() throws Exception {
        mvc(ada()).perform(get(url()).param("month", "2026-10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.month").value("2026-10"))
                .andExpect(jsonPath("$.paymentCount").value(1));
    }

    @Test
    void unknownUserIs404() throws Exception {
        mvc(UserProfileLookup.notFound()).perform(get(url()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("USER_NOT_FOUND"));
    }

    @Test
    void unavailableIs503() throws Exception {
        mvc(UserProfileLookup.unavailable()).perform(get(url()))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.code").value("USER_LOOKUP_UNAVAILABLE"));
    }

    @Test
    void malformedMonthIs400() throws Exception {
        mvc(ada()).perform(get(url()).param("month", "november"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
    }
}
