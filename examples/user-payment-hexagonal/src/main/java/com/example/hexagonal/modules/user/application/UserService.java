package com.example.hexagonal.modules.user.application;

import com.example.hexagonal.modules.user.domain.User;
import com.example.hexagonal.modules.user.in_ports.CreateUserPort;
import com.example.hexagonal.modules.user.in_ports.GetUserPort;
import com.example.hexagonal.modules.user.out_ports.UserStorePort;

import java.util.Optional;
import java.util.UUID;

/** Implements the User module's inbound ports. No Spring/JPA types are used here. */
public final class UserService implements CreateUserPort, GetUserPort {

    private final UserStorePort userStore;

    public UserService(UserStorePort userStore) {
        this.userStore = userStore;
    }

    @Override
    public User createUser(String name, String email) {
        return userStore.save(User.create(name, email));
    }

    @Override
    public Optional<User> getUser(UUID userId) {
        return userStore.findById(userId);
    }
}
