package com.bankingsystem.dto.response;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class CreditInfoResponse {
    private BigDecimal currentDebt;
    private BigDecimal creditLimit;
    private BigDecimal availableCredit;
    private boolean isSuspended;
    private BigDecimal minPayment;
    private String dueDate;
    private BigDecimal interestRate;
}