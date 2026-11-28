package com.example.hexagonal.modules.user.adapters.inbound.rest.dto;

import com.example.hexagonal.modules.user.domain.User;
import java.util.UUID;

public record UserResponse(UUID id, String name, String email) {
    public static UserResponse from(User user) {
        return new UserResponse(user.id(), user.name(), user.email());
    }
}
