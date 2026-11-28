package com.example.hexagonal.modules.user.in_ports;

import com.example.hexagonal.modules.user.domain.User;

public interface CreateUserPort {
    User createUser(String name, String email);
}
