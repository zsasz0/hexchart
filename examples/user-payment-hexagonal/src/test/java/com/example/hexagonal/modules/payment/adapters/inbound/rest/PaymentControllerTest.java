package com.example.hexagonal.modules.payment.adapters.inbound.rest;

import com.example.hexagonal.modules.payment.application.PaymentService;
import com.example.hexagonal.modules.payment.out_ports.PaymentStorePort;
import com.example.hexagonal.modules.payment.out_ports.UserReferencePort.UserLookupStatus;
import com.example.hexagonal.modules.payment.domain.Payment;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Driving-adapter test: real controller and advice, core built from fakes. No database. */
class PaymentControllerTest {

    private MockMvc mvc(UserLookupStatus status) {
        List<Payment> saved = new ArrayList<>();
        PaymentStorePort store = new PaymentStorePort() {
            public Payment save(Payment p) { saved.add(p); return p; }
            public Optional<Payment> findById(UUID id) { return saved.stream().filter(p -> p.id().equals(id)).findFirst(); }
            public List<Payment> findByUserId(UUID id) { return saved.stream().filter(p -> p.userId().equals(id)).toList(); }
        };
        PaymentService service = new PaymentService(store, id -> status);
        return MockMvcBuilders.standaloneSetup(new PaymentController(service, service, service))
                .setControllerAdvice(new PaymentExceptionHandler())
                .build();
    }

    private static final String BODY = "{\"amount\":10.50,\"description\":\"Plan\"}";

    @Test
    void created() throws Exception {
        mvc(UserLookupStatus.EXISTS)
                .perform(post("/api/users/" + UUID.randomUUID() + "/payments")
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.description").value("Plan"));
    }

    @Test
    void unknownUserIs404() throws Exception {
        mvc(UserLookupStatus.NOT_FOUND)
                .perform(post("/api/users/" + UUID.randomUUID() + "/payments")
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("USER_NOT_FOUND"));
    }

    @Test
    void unavailableIs503() throws Exception {
        mvc(UserLookupStatus.UNAVAILABLE)
                .perform(post("/api/users/" + UUID.randomUUID() + "/payments")
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isServiceUnavailable());
    }

    @Test
    void missingAmountIs400() throws Exception {
        mvc(UserLookupStatus.EXISTS)
                .perform(post("/api/users/" + UUID.randomUUID() + "/payments")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"description\":\"Plan\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void unknownPaymentIs404() throws Exception {
        mvc(UserLookupStatus.EXISTS)
                .perform(get("/api/payments/" + UUID.randomUUID()))
                .andExpect(status().isNotFound());
    }
}
