package com.example.hexagonal.modules.payment.adapters.inbound.rest;

import com.example.hexagonal.modules.payment.adapters.inbound.rest.dto.ApiError;
import com.example.hexagonal.modules.payment.application.UnknownUserForPaymentException;
import com.example.hexagonal.modules.payment.application.UserUnavailableException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/** Scoped to this module's controllers only. Translates core outcomes into HTTP codes. */
@RestControllerAdvice(assignableTypes = {PaymentController.class, UserPaymentsController.class})
public class PaymentExceptionHandler {

    @ExceptionHandler(UnknownUserForPaymentException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ApiError handleUnknownUser(UnknownUserForPaymentException exception) {
        return new ApiError("USER_NOT_FOUND", "The referenced user does not exist");
    }

    @ExceptionHandler(UserUnavailableException.class)
    @ResponseStatus(HttpStatus.SERVICE_UNAVAILABLE)
    public ApiError handleUserUnavailable(UserUnavailableException exception) {
        return new ApiError("USER_LOOKUP_UNAVAILABLE", "The user could not be looked up right now; please try again");
    }

    @ExceptionHandler({IllegalArgumentException.class, MethodArgumentTypeMismatchException.class})
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiError handleInvalidInput(Exception exception) {
        // Raw domain text is not sent to clients.
        return new ApiError("INVALID_REQUEST", "The request is not valid");
    }
}
