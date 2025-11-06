package com.bankingsystem.dto.request;

import com.bankingsystem.model.enums.CardType;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class CardApplicationRequest {

    @NotNull(message = "User ID is required")
    private Long userId;

    @NotNull(message = "Card type is required")
    private CardType cardType;

    private Double requestedCreditLimit;

    private String binType; // For bank integration

    @NotNull(message = "PIN is required")
    private String pin;
}