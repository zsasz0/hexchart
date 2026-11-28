package com.example.hexagonal.modules.user.adapters.inbound.rest;

import com.example.hexagonal.modules.user.adapters.inbound.rest.dto.ApiError;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Scoped to this module's controller only, so it never sees another module's exceptions. */
@RestControllerAdvice(assignableTypes = UserController.class)
public class UserExceptionHandler {

    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiError handleInvalidInput(IllegalArgumentException exception) {
        // Raw domain text is not sent to clients.
        return new ApiError("INVALID_REQUEST", "The request is not valid");
    }
}
