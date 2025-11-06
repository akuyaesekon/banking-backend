package com.bankingsystem.dto.response;

import com.bankingsystem.model.enums.CardType;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class CardResponse {

    private Long id;
    private Long userId;
    private String cardNumber;
    private String cardReference; // From bank
    private CardType cardType;
    private BigDecimal creditLimit;
    private BigDecimal availableCredit;
    private boolean isActive;
    private LocalDateTime createdAt;
    private LocalDateTime expiresAt;
    private String status; // ACTIVE, INACTIVE, BLOCKED

    // Masked card number for security
    public String getMaskedCardNumber() {
        if (cardNumber == null || cardNumber.length() < 8) {
            return cardNumber;
        }
        return "**** **** **** " + cardNumber.substring(cardNumber.length() - 4);
    }
}