package com.example.hexagonal.modules.user.adapters.inbound.rest.dto;

/** User module's own error body. Each module owns its error shape; nothing is shared. */
public record ApiError(String code, String message) {
}
