package com.example.hexagonal.modules.payment.adapters.outbound.useracl;

import com.example.hexagonal.modules.payment.domain.UserSummary;
import com.example.hexagonal.modules.payment.out_ports.UserProfilePort;
import com.example.hexagonal.modules.payment.out_ports.UserReferencePort;
import com.example.hexagonal.modules.user.domain.User;
import com.example.hexagonal.modules.user.in_ports.GetUserPort;

import java.util.Optional;
import java.util.UUID;

/**
 * Payment-side ACL. It is the only Payment package allowed to know User's public ports.
 * It implements two Payment-owned ports. Translate and delegate only: no payment rules,
 * no user rules. Technical failures stop here and become the port-level result UNAVAILABLE.
 * <p>
 * There is no DTO between the modules: both run in one process, so there is no wire format
 * to describe. The ACL maps User's answer straight into Payment's own UserSummary (Guide 2 section 9).
 */
public class UserAclAdapter implements UserReferencePort, UserProfilePort {

    private final GetUserPort getUserPort;

    public UserAclAdapter(GetUserPort getUserPort) {
        this.getUserPort = getUserPort;
    }

    @Override
    public UserLookupStatus checkUser(UUID userId) {
        try {
            return getUserPort.getUser(userId).isPresent()
                    ? UserLookupStatus.EXISTS
                    : UserLookupStatus.NOT_FOUND;
        } catch (RuntimeException technicalFailure) {
            return UserLookupStatus.UNAVAILABLE;
        }
    }

    @Override
    public UserProfileLookup findUser(UUID userId) {
        try {
            Optional<User> user = getUserPort.getUser(userId);
            return user.map(UserAclAdapter::toSummary)
                    .map(UserProfileLookup::found)
                    .orElseGet(UserProfileLookup::notFound);
        } catch (RuntimeException technicalFailure) {
            return UserProfileLookup.unavailable();
        }
    }

    private static UserSummary toSummary(User user) {
        return new UserSummary(user.id(), user.name(), user.email());
    }
}
