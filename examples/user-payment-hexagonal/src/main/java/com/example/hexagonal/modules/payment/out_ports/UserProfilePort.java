package com.example.hexagonal.modules.payment.out_ports;

import com.example.hexagonal.modules.payment.domain.UserSummary;
import java.util.UUID;

/**
 * Payment-owned outbound port: "give me the user's name and email".
 * Next to UserReferencePort (which only answers "does the user exist?"), this one returns data,
 * so its adapter needs a mapping step. Failure is part of the result, never an exception.
 */
public interface UserProfilePort {

    UserProfileLookup findUser(UUID userId);

    enum Status { FOUND, NOT_FOUND, UNAVAILABLE }

    record UserProfileLookup(Status status, UserSummary user) {
        public UserProfileLookup {
            if (status == null) throw new IllegalArgumentException("Status is required");
            if (status == Status.FOUND && user == null) {
                throw new IllegalArgumentException("A found user must be present");
            }
        }

        public static UserProfileLookup found(UserSummary user) { return new UserProfileLookup(Status.FOUND, user); }
        public static UserProfileLookup notFound() { return new UserProfileLookup(Status.NOT_FOUND, null); }
        public static UserProfileLookup unavailable() { return new UserProfileLookup(Status.UNAVAILABLE, null); }
    }
}
