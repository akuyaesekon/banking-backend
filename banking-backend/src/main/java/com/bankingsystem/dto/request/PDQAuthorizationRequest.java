package com.bankingsystem.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class PDQAuthorizationRequest {

    @NotBlank(message = "Card number is required")
    private String cardNumber;

    @NotNull(message = "Amount is required")
    @DecimalMin(value = "0.01", message = "Amount must be greater than 0")
    private BigDecimal amount;

    @NotBlank(message = "Merchant ID is required")
    private String merchantId;

    @NotBlank(message = "Terminal ID is required")
    private String terminalId;

    @NotBlank(message = "Transaction reference is required")
    private String transactionReference;

    private String location;

    private String fuelType;

    private String pin; // For PIN-based transactions
}