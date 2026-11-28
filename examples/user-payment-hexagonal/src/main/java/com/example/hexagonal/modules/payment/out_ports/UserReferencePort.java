package com.example.hexagonal.modules.payment.out_ports;

import java.util.UUID;

/**
 * Payment-owned outbound port: what Payment needs to know about a user.
 * The result type can report failure, so the same port still works when the
 * adapter later becomes a network client (Guide 2 section 4, Guide 3 section 2).
 */
public interface UserReferencePort {

    UserLookupStatus checkUser(UUID userId);

    enum UserLookupStatus {
        EXISTS,
        NOT_FOUND,
        UNAVAILABLE
    }
}
