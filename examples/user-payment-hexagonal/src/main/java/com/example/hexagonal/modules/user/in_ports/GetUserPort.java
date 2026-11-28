package com.example.hexagonal.modules.user.in_ports;

import com.example.hexagonal.modules.user.domain.User;
import java.util.Optional;
import java.util.UUID;

/** Public User-module operation; other modules may consume this port. */
public interface GetUserPort {
    Optional<User> getUser(UUID userId);
}
