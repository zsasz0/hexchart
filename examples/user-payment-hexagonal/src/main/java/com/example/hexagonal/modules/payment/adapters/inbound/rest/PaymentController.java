package com.example.hexagonal.modules.payment.adapters.inbound.rest;

import com.example.hexagonal.modules.payment.adapters.inbound.rest.dto.CreatePaymentRequest;
import com.example.hexagonal.modules.payment.adapters.inbound.rest.dto.PaymentResponse;
import com.example.hexagonal.modules.payment.in_ports.CreatePaymentPort;
import com.example.hexagonal.modules.payment.in_ports.GetPaymentPort;
import com.example.hexagonal.modules.payment.in_ports.GetPaymentsForUserPort;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/** REST driving adapter for the Payment hexagon. */
@RestController
@RequestMapping("/api")
public class PaymentController {

    private final CreatePaymentPort createPaymentPort;
    private final GetPaymentPort getPaymentPort;
    private final GetPaymentsForUserPort getPaymentsForUserPort;

    public PaymentController(
            CreatePaymentPort createPaymentPort,
            GetPaymentPort getPaymentPort,
            GetPaymentsForUserPort getPaymentsForUserPort) {
        this.createPaymentPort = createPaymentPort;
        this.getPaymentPort = getPaymentPort;
        this.getPaymentsForUserPort = getPaymentsForUserPort;
    }

    @PostMapping("/users/{userId}/payments")
    @ResponseStatus(HttpStatus.CREATED)
    public PaymentResponse createForUser(
            @PathVariable UUID userId,
            @Valid @RequestBody CreatePaymentRequest request) {
        return PaymentResponse.from(createPaymentPort.createPayment(
                userId, request.amount(), request.description()
        ));
    }

    @GetMapping("/payments/{paymentId}")
    public ResponseEntity<PaymentResponse> getPayment(@PathVariable UUID paymentId) {
        return getPaymentPort.getPayment(paymentId)
                .map(PaymentResponse::from)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping("/users/{userId}/payments")
    public List<PaymentResponse> getPaymentsForUser(@PathVariable UUID userId) {
        return getPaymentsForUserPort.getPaymentsForUser(userId)
                .stream()
                .map(PaymentResponse::from)
                .toList();
    }
}
