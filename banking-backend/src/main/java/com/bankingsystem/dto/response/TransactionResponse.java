package com.bankingsystem.dto.response;

import com.bankingsystem.model.enums.TransactionStatus;
import com.bankingsystem.model.enums.TransactionType;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class TransactionResponse {

    private Long id;
    private String transactionId;
    private Long userId;
    private String cardNumber;
    private TransactionType type;
    private BigDecimal amount;
    private BigDecimal fee;
    private BigDecimal netAmount;
    private BigDecimal balanceBefore;
    private BigDecimal balanceAfter;
    private TransactionStatus status;
    private String description;
    private String reference;
    private String merchantId;
    private String terminalId;
    private String location;
    private String fuelType;
    private String authorizationCode;
    private LocalDateTime createdAt;

    // Masked card number
    public String getMaskedCardNumber() {
        if (cardNumber == null || cardNumber.length() < 8) {
            return cardNumber;
        }
        return "**** **** **** " + cardNumber.substring(cardNumber.length() - 4);
    }
}