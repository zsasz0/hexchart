package com.example.hexagonal.modules.payment.adapters.outbound.useracl;

import com.example.hexagonal.modules.payment.domain.UserSummary;
import com.example.hexagonal.modules.payment.out_ports.UserProfilePort.Status;
import com.example.hexagonal.modules.payment.out_ports.UserProfilePort.UserProfileLookup;
import com.example.hexagonal.modules.payment.out_ports.UserReferencePort.UserLookupStatus;
import com.example.hexagonal.modules.user.domain.User;
import com.example.hexagonal.modules.user.in_ports.GetUserPort;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/** The ACL maps the provider's answer to Payment's own types and absorbs failures. */
class UserAclAdapterTest {

    @Test
    void presentUserIsExists() {
        GetUserPort provider = id -> Optional.of(new User(id, "Ada", "ada@example.com"));
        assertEquals(UserLookupStatus.EXISTS,
                new UserAclAdapter(provider).checkUser(UUID.randomUUID()));
    }

    @Test
    void emptyIsNotFound() {
        GetUserPort provider = id -> Optional.empty();
        assertEquals(UserLookupStatus.NOT_FOUND,
                new UserAclAdapter(provider).checkUser(UUID.randomUUID()));
    }

    @Test
    void providerFailureBecomesUnavailable() {
        GetUserPort provider = id -> { throw new IllegalStateException("boom"); };
        assertEquals(UserLookupStatus.UNAVAILABLE,
                new UserAclAdapter(provider).checkUser(UUID.randomUUID()));
    }

    // ---- findUser: User (provider type) -> UserSummary (Payment's own type), no DTO in between ----

    @Test
    void findUserMapsProviderUserToPaymentsOwnSummary() {
        UUID id = UUID.randomUUID();
        GetUserPort provider = ignored -> Optional.of(new User(id, "Ada", "ada@example.com"));

        UserProfileLookup result = new UserAclAdapter(provider).findUser(id);

        assertEquals(Status.FOUND, result.status());
        assertEquals(new UserSummary(id, "Ada", "ada@example.com"), result.user());
    }

    @Test
    void findUserEmptyIsNotFound() {
        GetUserPort provider = id -> Optional.empty();

        UserProfileLookup result = new UserAclAdapter(provider).findUser(UUID.randomUUID());

        assertEquals(Status.NOT_FOUND, result.status());
        assertNull(result.user());
    }

    @Test
    void findUserProviderFailureBecomesUnavailable() {
        GetUserPort provider = id -> { throw new IllegalStateException("boom"); };

        assertEquals(Status.UNAVAILABLE, new UserAclAdapter(provider).findUser(UUID.randomUUID()).status());
    }
}
