package com.bankingsystem.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.BAD_REQUEST)
public class KYCValidationException extends RuntimeException {

    public KYCValidationException() {
        super("KYC validation failed");
    }

    public KYCValidationException(String message) {
        super(message);
    }

    public KYCValidationException(String message, Throwable cause) {
        super(message, cause);
    }

    public KYCValidationException(String customerId, String validationField) {
        super(String.format("KYC validation failed for customer %s: %s is required",
                customerId, validationField));
    }
}