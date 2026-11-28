package com.example.hexagonal.modules.payment.adapters.inbound.rest.dto;

/** Payment module's own error body. */
public record ApiError(String code, String message) {
}
