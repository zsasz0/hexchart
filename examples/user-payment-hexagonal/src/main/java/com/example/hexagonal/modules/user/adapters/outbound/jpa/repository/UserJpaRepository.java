package com.example.hexagonal.modules.user.adapters.outbound.jpa.repository;

import com.example.hexagonal.modules.user.adapters.outbound.jpa.entity.UserJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;

public interface UserJpaRepository extends JpaRepository<UserJpaEntity, UUID> {
}
