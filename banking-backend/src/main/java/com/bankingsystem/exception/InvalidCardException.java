package com.bankingsystem.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.BAD_REQUEST)
public class InvalidCardException extends RuntimeException {

    public InvalidCardException() {
        super("Invalid card details provided");
    }

    public InvalidCardException(String message) {
        super(message);
    }

    public InvalidCardException(String message, Throwable cause) {
        super(message, cause);
    }

    public InvalidCardException(String cardNumber, String reason) {
        super(String.format("Card %s is invalid: %s", cardNumber, reason));
    }
}