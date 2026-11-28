package com.example.hexagonal.modules.user.application;

import com.example.hexagonal.modules.user.domain.User;
import com.example.hexagonal.modules.user.out_ports.UserStorePort;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class UserServiceTest {

    @Test
    void createsAndFindsUser() {
        UserService service = new UserService(new InMemoryUserStore());

        User created = service.createUser(" Ada ", "ada@example.com");

        assertEquals("Ada", service.getUser(created.id()).orElseThrow().name());
    }

    @Test
    void unknownUserIsEmpty() {
        UserService service = new UserService(new InMemoryUserStore());
        assertTrue(service.getUser(UUID.randomUUID()).isEmpty());
    }

    @Test
    void rejectsBlankName() {
        UserService service = new UserService(new InMemoryUserStore());
        assertThrows(IllegalArgumentException.class, () -> service.createUser(" ", "a@b.c"));
    }

    private static final class InMemoryUserStore implements UserStorePort {
        private final Map<UUID, User> users = new HashMap<>();
        @Override public User save(User user) { users.put(user.id(), user); return user; }
        @Override public Optional<User> findById(UUID id) { return Optional.ofNullable(users.get(id)); }
    }
}
