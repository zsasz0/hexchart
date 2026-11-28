package com.example.hexagonal.modules.user.adapters.inbound.rest;

import com.example.hexagonal.modules.user.adapters.inbound.rest.dto.CreateUserRequest;
import com.example.hexagonal.modules.user.adapters.inbound.rest.dto.UserResponse;
import com.example.hexagonal.modules.user.in_ports.CreateUserPort;
import com.example.hexagonal.modules.user.in_ports.GetUserPort;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/** REST driving adapter for the User hexagon. */
@RestController
@RequestMapping("/api/users")
public class UserController {

    private final CreateUserPort createUserPort;
    private final GetUserPort getUserPort;

    public UserController(CreateUserPort createUserPort, GetUserPort getUserPort) {
        this.createUserPort = createUserPort;
        this.getUserPort = getUserPort;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse create(@Valid @RequestBody CreateUserRequest request) {
        return UserResponse.from(createUserPort.createUser(request.name(), request.email()));
    }

    @GetMapping("/{userId}")
    public ResponseEntity<UserResponse> getById(@PathVariable UUID userId) {
        // "Not found" is an HTTP outcome decided here, from an empty Optional.
        return getUserPort.getUser(userId)
                .map(UserResponse::from)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }
}
