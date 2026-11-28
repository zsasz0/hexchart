package com.example.hexagonal.main;

import com.example.hexagonal.modules.payment.adapters.outbound.jpa.PaymentJpaAdapter;
import com.example.hexagonal.modules.payment.adapters.outbound.jpa.repository.PaymentJpaRepository;
import com.example.hexagonal.modules.payment.adapters.outbound.useracl.UserAclAdapter;
import com.example.hexagonal.modules.payment.application.PaymentService;
import com.example.hexagonal.modules.payment.application.UserPaymentsService;
import com.example.hexagonal.modules.payment.out_ports.PaymentStorePort;
import com.example.hexagonal.modules.payment.out_ports.UserProfilePort;
import com.example.hexagonal.modules.payment.out_ports.UserReferencePort;
import com.example.hexagonal.modules.user.adapters.outbound.jpa.UserJpaAdapter;
import com.example.hexagonal.modules.user.adapters.outbound.jpa.repository.UserJpaRepository;
import com.example.hexagonal.modules.user.application.UserService;
import com.example.hexagonal.modules.user.in_ports.GetUserPort;
import com.example.hexagonal.modules.user.out_ports.UserStorePort;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

/**
 * Composition root: the only place that wires both modules together and the only
 * place that creates adapters and services. Spring/JPA details remain outside the
 * domain and application code.
 */
@Configuration
public class CompositionRoot {

    @Bean
    public UserStorePort userStorePort(UserJpaRepository repository) {
        return new UserJpaAdapter(repository);
    }

    @Bean
    public PaymentStorePort paymentStorePort(PaymentJpaRepository repository) {
        return new PaymentJpaAdapter(repository);
    }

    @Bean
    public UserService userService(UserStorePort userStorePort) {
        return new UserService(userStorePort);
    }

    /**
     * One ACL implements both Payment-owned user ports (UserReferencePort and UserProfilePort).
     * It is registered once, under its own type, so each service receives it by interface
     * without Spring seeing two candidate beans.
     */
    @Bean
    public UserAclAdapter userAclAdapter(GetUserPort getUserPort) {
        return new UserAclAdapter(getUserPort);
    }

    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }

    @Bean
    public PaymentService paymentService(
            PaymentStorePort paymentStorePort,
            UserReferencePort userReferencePort) {
        return new PaymentService(paymentStorePort, userReferencePort);
    }

    @Bean
    public UserPaymentsService userPaymentsService(
            PaymentStorePort paymentStorePort,
            UserProfilePort userProfilePort,
            Clock clock) {
        return new UserPaymentsService(paymentStorePort, userProfilePort, clock);
    }
}
