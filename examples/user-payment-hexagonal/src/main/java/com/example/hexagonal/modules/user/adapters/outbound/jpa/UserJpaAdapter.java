package com.example.hexagonal.modules.user.adapters.outbound.jpa;

import com.example.hexagonal.modules.user.adapters.outbound.jpa.mapper.UserJpaMapper;
import com.example.hexagonal.modules.user.adapters.outbound.jpa.repository.UserJpaRepository;
import com.example.hexagonal.modules.user.domain.User;
import com.example.hexagonal.modules.user.out_ports.UserStorePort;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

public class UserJpaAdapter implements UserStorePort {

    private final UserJpaRepository repository;
    private final UserJpaMapper mapper;

    public UserJpaAdapter(UserJpaRepository repository) {
        this.repository = repository;
        this.mapper = new UserJpaMapper();
    }

    @Override
    @Transactional
    public User save(User user) {
        return mapper.toDomain(repository.save(mapper.toEntity(user)));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<User> findById(UUID userId) {
        return repository.findById(userId).map(mapper::toDomain);
    }
}
