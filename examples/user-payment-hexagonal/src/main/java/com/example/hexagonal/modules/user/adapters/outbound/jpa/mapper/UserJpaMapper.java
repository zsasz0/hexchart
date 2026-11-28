package com.example.hexagonal.modules.user.adapters.outbound.jpa.mapper;

import com.example.hexagonal.modules.user.adapters.outbound.jpa.entity.UserJpaEntity;
import com.example.hexagonal.modules.user.domain.User;

public class UserJpaMapper {

    public UserJpaEntity toEntity(User user) {
        UserJpaEntity entity = new UserJpaEntity();
        entity.setId(user.id());
        entity.setName(user.name());
        entity.setEmail(user.email());
        return entity;
    }

    public User toDomain(UserJpaEntity entity) {
        return new User(entity.getId(), entity.getName(), entity.getEmail());
    }
}
