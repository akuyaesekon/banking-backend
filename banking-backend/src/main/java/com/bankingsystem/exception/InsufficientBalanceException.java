package com.bankingsystem.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

import java.math.BigDecimal;

@ResponseStatus(HttpStatus.BAD_REQUEST)
public class InsufficientBalanceException extends RuntimeException {

    public InsufficientBalanceException() {
        super("Insufficient balance in account");
    }

    public InsufficientBalanceException(String message) {
        super(message);
    }

    public InsufficientBalanceException(String message, Throwable cause) {
        super(message, cause);
    }

    public InsufficientBalanceException(Double currentBalance, Double requiredAmount) {
        super(String.format("Insufficient balance. Current balance: %.2f, Required amount: %.2f",
                currentBalance, requiredAmount));
    }

    // Add constructor for BigDecimal parameters
    public InsufficientBalanceException(BigDecimal currentBalance, BigDecimal requiredAmount) {
        super(String.format("Insufficient balance. Current balance: %.2f, Required amount: %.2f",
                currentBalance, requiredAmount));
    }

    // Add constructor for BigDecimal parameters with custom message
    public InsufficientBalanceException(BigDecimal currentBalance, BigDecimal requiredAmount, String message) {
        super(String.format("%s Current balance: %.2f, Required amount: %.2f",
                message, currentBalance, requiredAmount));
    }
}