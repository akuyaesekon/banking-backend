package com.bankingsystem.dto.response;

import lombok.Data;

@Data
public class PDQResponse {

    private String transactionId;
    private String status; // APPROVED, DECLINED, PENDING
    private String responseCode;
    private String responseMessage;
    private String authorizationCode;
    private String cardNumber;
    private String maskedCardNumber;
    private String amount;
    private String merchantId;
    private String terminalId;
    private String transactionReference;
    private String timestamp;

    // Additional fields for bank integration
    private String bankReference;
    private boolean bankNotified;

    public String getMaskedCardNumber() {
        if (cardNumber == null || cardNumber.length() < 8) {
            return cardNumber;
        }
        return "**** **** **** " + cardNumber.substring(cardNumber.length() - 4);
    }
}