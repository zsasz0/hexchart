package com.example.hexagonal.modules.payment.application;

public class UnknownUserForPaymentException extends RuntimeException {
    public UnknownUserForPaymentException() {
        super("The referenced user does not exist");
    }
}
