package com.example.hexagonal.modules.payment.application;

public class UserUnavailableException extends RuntimeException {
    public UserUnavailableException() {
        super("User lookup is unavailable");
    }
}
