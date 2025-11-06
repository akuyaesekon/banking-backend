package com.bankingsystem.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

@Service
@RequiredArgsConstructor
@Slf4j
public class BankIntegrationService {

    private final RestTemplate restTemplate;
    private final AuditLogService auditLogService;

    @Value("${app.bank.api-url}")
    private String bankApiUrl;

    @Value("${app.bank.api-key}")
    private String bankApiKey;

    public boolean sendKYCApproval(String userId, String userType, Double monthlyIncome) {
        try {
            HttpHeaders headers = createHeaders();

            String requestBody = String.format(
                    "{\"user_id\": \"%s\", \"user_type\": \"%s\", \"monthly_income\": %.2f, \"action\": \"KYC_APPROVED\"}",
                    userId, userType, monthlyIncome
            );

            HttpEntity<String> entity = new HttpEntity<>(requestBody, headers);

            ResponseEntity<String> response = restTemplate.exchange(
                    bankApiUrl + "/kyc/approval",
                    HttpMethod.POST,
                    entity,
                    String.class
            );

            boolean success = response.getStatusCode() == HttpStatus.OK;

            auditLogService.logAction("BANK_KYC_NOTIFICATION",
                    String.format("KYC approval sent to bank for user %s: %s", userId, success ? "SUCCESS" : "FAILED"),
                    null, null, "BANK_INTEGRATION", null, success);

            return success;

        } catch (Exception e) {
            log.error("Error sending KYC approval to bank: {}", e.getMessage());
            auditLogService.logAction("BANK_KYC_NOTIFICATION_FAILED",
                    "Failed to send KYC approval to bank: " + e.getMessage(),
                    null, null, "BANK_INTEGRATION", null, false);
            return false;
        }
    }

    public boolean sendCardCreationRequest(String userId, String cardType, String cardNumber, Double creditLimit) {
        try {
            HttpHeaders headers = createHeaders();

            String requestBody = String.format(
                    "{\"user_id\": \"%s\", \"card_type\": \"%s\", \"card_number\": \"%s\", \"credit_limit\": %.2f, \"action\": \"CREATE_CARD\"}",
                    userId, cardType, cardNumber, creditLimit
            );

            HttpEntity<String> entity = new HttpEntity<>(requestBody, headers);

            ResponseEntity<String> response = restTemplate.exchange(
                    bankApiUrl + "/card/create",
                    HttpMethod.POST,
                    entity,
                    String.class
            );

            boolean success = response.getStatusCode() == HttpStatus.OK;

            auditLogService.logAction("BANK_CARD_CREATION",
                    String.format("Card creation request sent to bank for user %s: %s", userId, success ? "SUCCESS" : "FAILED"),
                    null, null, "BANK_INTEGRATION", null, success);

            return success;

        } catch (Exception e) {
            log.error("Error sending card creation request to bank: {}", e.getMessage());
            auditLogService.logAction("BANK_CARD_CREATION_FAILED",
                    "Failed to send card creation request to bank: " + e.getMessage(),
                    null, null, "BANK_INTEGRATION", null, false);
            return false;
        }
    }

    public boolean notifyTransaction(String cardReference, String amount, String transactionId) {
        try {
            HttpHeaders headers = createHeaders();

            String requestBody = String.format(
                    "{\"card_reference\": \"%s\", \"amount\": \"%s\", \"transaction_id\": \"%s\", \"action\": \"TRANSACTION_MIRROR\"}",
                    cardReference, amount, transactionId
            );

            HttpEntity<String> entity = new HttpEntity<>(requestBody, headers);

            ResponseEntity<String> response = restTemplate.exchange(
                    bankApiUrl + "/transaction/mirror",
                    HttpMethod.POST,
                    entity,
                    String.class
            );

            boolean success = response.getStatusCode() == HttpStatus.OK;

            if (success) {
                log.debug("Transaction successfully mirrored to bank: {}", transactionId);
            } else {
                log.warn("Failed to mirror transaction to bank: {}", transactionId);
            }

            return success;

        } catch (Exception e) {
            log.error("Error notifying bank about transaction: {}", e.getMessage());
            // Don't fail the transaction if bank notification fails
            return false;
        }
    }

    public boolean requestCreditRelease(String userId, String amount, String transactionId) {
        try {
            HttpHeaders headers = createHeaders();

            String requestBody = String.format(
                    "{\"user_id\": \"%s\", \"amount\": \"%s\", \"transaction_id\": \"%s\", \"action\": \"CREDIT_RELEASE\"}",
                    userId, amount, transactionId
            );

            HttpEntity<String> entity = new HttpEntity<>(requestBody, headers);

            ResponseEntity<String> response = restTemplate.exchange(
                    bankApiUrl + "/credit/release",
                    HttpMethod.POST,
                    entity,
                    String.class
            );

            boolean success = response.getStatusCode() == HttpStatus.OK;

            auditLogService.logAction("BANK_CREDIT_RELEASE",
                    String.format("Credit release request sent to bank for user %s, amount %s: %s",
                            userId, amount, success ? "SUCCESS" : "FAILED"),
                    null, null, "BANK_INTEGRATION", null, success);

            return success;

        } catch (Exception e) {
            log.error("Error requesting credit release from bank: {}", e.getMessage());
            auditLogService.logAction("BANK_CREDIT_RELEASE_FAILED",
                    "Failed to request credit release from bank: " + e.getMessage(),
                    null, null, "BANK_INTEGRATION", null, false);
            return false;
        }
    }

    public boolean sendSettlementNotification(String settlementAmount, String transactionCount) {
        try {
            HttpHeaders headers = createHeaders();

            String requestBody = String.format(
                    "{\"settlement_amount\": \"%s\", \"transaction_count\": \"%s\", \"action\": \"DAILY_SETTLEMENT\"}",
                    settlementAmount, transactionCount
            );

            HttpEntity<String> entity = new HttpEntity<>(requestBody, headers);

            ResponseEntity<String> response = restTemplate.exchange(
                    bankApiUrl + "/settlement/daily",
                    HttpMethod.POST,
                    entity,
                    String.class
            );

            boolean success = response.getStatusCode() == HttpStatus.OK;

            auditLogService.logAction("BANK_SETTLEMENT_NOTIFICATION",
                    String.format("Daily settlement notification sent to bank: Amount %s, Count %s: %s",
                            settlementAmount, transactionCount, success ? "SUCCESS" : "FAILED"),
                    null, null, "BANK_INTEGRATION", null, success);

            return success;

        } catch (Exception e) {
            log.error("Error sending settlement notification to bank: {}", e.getMessage());
            auditLogService.logAction("BANK_SETTLEMENT_NOTIFICATION_FAILED",
                    "Failed to send settlement notification to bank: " + e.getMessage(),
                    null, null, "BANK_INTEGRATION", null, false);
            return false;
        }
    }

    private HttpHeaders createHeaders() {
        HttpHeaders headers = new HttpHeaders();
        headers.set("API-KEY", bankApiKey);
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("X-Request-ID", java.util.UUID.randomUUID().toString());
        return headers;
    }
}