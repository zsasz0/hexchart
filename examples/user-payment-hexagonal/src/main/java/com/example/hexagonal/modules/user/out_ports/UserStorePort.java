package com.example.hexagonal.modules.user.out_ports;

import com.example.hexagonal.modules.user.domain.User;
import java.util.Optional;
import java.util.UUID;

/** Persistence contract owned by the User core. */
public interface UserStorePort {
    User save(User user);
    Optional<User> findById(UUID userId);
}
