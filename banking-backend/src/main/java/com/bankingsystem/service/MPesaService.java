package com.bankingsystem.service;

import com.bankingsystem.dto.request.MPesaCallbackRequest;
import com.bankingsystem.model.User;
import com.bankingsystem.model.Wallet;
import com.bankingsystem.model.Transaction;
import com.bankingsystem.model.enums.TransactionStatus;
import com.bankingsystem.model.enums.TransactionType;
import com.bankingsystem.repository.UserRepository;
import com.bankingsystem.repository.WalletRepository;
import com.bankingsystem.repository.TransactionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class MPesaService {

    private final UserRepository userRepository;
    private final WalletRepository walletRepository;
    private final TransactionRepository transactionRepository;
    private final WalletService walletService; // Now this is safe - no circular dependency
    private final RestTemplate restTemplate;
    private final AuditLogService auditLogService;

    @Value("${app.mpesa.consumer-key}")
    private String consumerKey;

    @Value("${app.mpesa.consumer-secret}")
    private String consumerSecret;

    @Value("${app.mpesa.paybill}")
    private String paybill;

    @Value("${app.mpesa.initiator-name}")
    private String initiatorName;

    @Value("${app.mpesa.security-credential}")
    private String securityCredential;

    public void processMPesaCallback(MPesaCallbackRequest callbackRequest) {
        log.info("Processing MPesa callback: {}", callbackRequest.getCheckoutRequestID());

        try {
            if (callbackRequest.getResultCode() == 0) {
                // Successful transaction
                processSuccessfulPayment(callbackRequest);
            } else {
                // Failed transaction
                processFailedPayment(callbackRequest);
            }
        } catch (Exception e) {
            log.error("Error processing MPesa callback: {}", e.getMessage(), e);
            auditLogService.logAction("MPESA_CALLBACK_ERROR",
                    "Error processing MPesa callback: " + e.getMessage(),
                    null, null, "MPESA", null, false);
        }
    }

    private void processSuccessfulPayment(MPesaCallbackRequest callbackRequest) {
        // Extract payment details from callback
        String phoneNumber = extractPhoneNumber(callbackRequest);
        BigDecimal amount = extractAmount(callbackRequest);
        String transactionId = extractTransactionId(callbackRequest);

        if (phoneNumber == null || amount == null) {
            log.error("Invalid MPesa callback data");
            return;
        }

        // Find user by phone number
        Optional<User> userOpt = userRepository.findByPhoneNumber(phoneNumber);
        if (userOpt.isEmpty()) {
            log.error("User not found for phone number: {}", phoneNumber);
            return;
        }

        User user = userOpt.get();

        // Use the dedicated method in WalletService for MPesa top-ups
        walletService.processMPesaTopUp(user.getId(), amount, transactionId);

        log.info("MPesa top-up processed successfully for user: {}, amount: {}, ref: {}",
                phoneNumber, amount, transactionId);
    }

    private void processFailedPayment(MPesaCallbackRequest callbackRequest) {
        String phoneNumber = extractPhoneNumber(callbackRequest);
        String transactionId = extractTransactionId(callbackRequest);
        String errorMessage = callbackRequest.getResultDesc();

        auditLogService.logAction("MPESA_TOPUP_FAILED",
                String.format("MPesa top-up failed: %s, Transaction: %s, Error: %s",
                        phoneNumber, transactionId, errorMessage),
                phoneNumber, null, "MPESA", null, false);

        log.warn("MPesa top-up failed for user: {}, transaction: {}, error: {}",
                phoneNumber, transactionId, errorMessage);
    }

    public boolean initiateSTKPush(String phoneNumber, BigDecimal amount, String accountReference) {
        try {
            String accessToken = getAccessToken();
            if (accessToken == null) {
                log.error("Failed to get MPesa access token");
                return false;
            }

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.setBearerAuth(accessToken);

            String timestamp = getTimestamp();
            String password = getPassword(timestamp);

            String requestBody = String.format(
                    "{" +
                            "\"BusinessShortCode\": \"%s\"," +
                            "\"Password\": \"%s\"," +
                            "\"Timestamp\": \"%s\"," +
                            "\"TransactionType\": \"CustomerPayBillOnline\"," +
                            "\"Amount\": \"%s\"," +
                            "\"PartyA\": \"%s\"," +
                            "\"PartyB\": \"%s\"," +
                            "\"PhoneNumber\": \"%s\"," +
                            "\"CallBackURL\": \"%s\"," +
                            "\"AccountReference\": \"%s\"," +
                            "\"TransactionDesc\": \"Wallet Top-up\"" +
                            "}",
                    paybill, password, timestamp, amount.intValue(),
                    phoneNumber, paybill, phoneNumber,
                    "https://your-callback-url.com/api/v1/mpesa/callback",
                    accountReference
            );

            HttpEntity<String> entity = new HttpEntity<>(requestBody, headers);

            ResponseEntity<String> response = restTemplate.exchange(
                    "https://sandbox.safaricom.co.ke/mpesa/stkpush/v1/processrequest",
                    HttpMethod.POST,
                    entity,
                    String.class
            );

            if (response.getStatusCode() == HttpStatus.OK) {
                log.info("STK Push initiated successfully for: {}, amount: {}", phoneNumber, amount);
                auditLogService.logAction("STK_PUSH_INITIATED",
                        String.format("STK Push initiated: %s, Amount: %s", phoneNumber, amount),
                        phoneNumber, null, "MPESA", null, true);
                return true;
            } else {
                log.error("Failed to initiate STK Push. Status: {}", response.getStatusCode());
                return false;
            }

        } catch (Exception e) {
            log.error("Error initiating STK Push: {}", e.getMessage(), e);
            auditLogService.logAction("STK_PUSH_FAILED",
                    "Failed to initiate STK Push: " + e.getMessage(),
                    phoneNumber, null, "MPESA", null, false);
            return false;
        }
    }

    private String getAccessToken() {
        try {
            String credentials = consumerKey + ":" + consumerSecret;
            String encodedCredentials = Base64.getEncoder().encodeToString(credentials.getBytes());

            HttpHeaders headers = new HttpHeaders();
            headers.set("Authorization", "Basic " + encodedCredentials);

            HttpEntity<String> entity = new HttpEntity<>(headers);

            ResponseEntity<String> response = restTemplate.exchange(
                    "https://sandbox.safaricom.co.ke/oauth/v1/generate?grant_type=client_credentials",
                    HttpMethod.GET,
                    entity,
                    String.class
            );

            if (response.getStatusCode() == HttpStatus.OK) {
                // Parse access token from response
                // This is a simplified implementation
                return "dummy-access-token"; // Replace with actual token extraction
            }
        } catch (Exception e) {
            log.error("Error getting MPesa access token: {}", e.getMessage());
        }
        return null;
    }

    private String getTimestamp() {
        return java.time.format.DateTimeFormatter.ofPattern("yyyyMMddHHmmss")
                .format(java.time.LocalDateTime.now());
    }

    private String getPassword(String timestamp) {
        String data = paybill + "bfb279f9aa9bdbcf158e97dd71a467cd2e0c893059b10f78e6b72ada1ed2c919" + timestamp;
        return Base64.getEncoder().encodeToString(data.getBytes());
    }

    private String extractPhoneNumber(MPesaCallbackRequest callbackRequest) {
        if (callbackRequest.getCallbackMetadata() != null &&
                callbackRequest.getCallbackMetadata().getItem() != null) {
            for (MPesaCallbackRequest.CallbackMetadata.Item item :
                    callbackRequest.getCallbackMetadata().getItem()) {
                if ("PhoneNumber".equals(item.getName())) {
                    return item.getValue().toString();
                }
            }
        }
        return null;
    }

    private BigDecimal extractAmount(MPesaCallbackRequest callbackRequest) {
        if (callbackRequest.getCallbackMetadata() != null &&
                callbackRequest.getCallbackMetadata().getItem() != null) {
            for (MPesaCallbackRequest.CallbackMetadata.Item item :
                    callbackRequest.getCallbackMetadata().getItem()) {
                if ("Amount".equals(item.getName())) {
                    return new BigDecimal(item.getValue().toString());
                }
            }
        }
        return null;
    }

    private String extractTransactionId(MPesaCallbackRequest callbackRequest) {
        if (callbackRequest.getCallbackMetadata() != null &&
                callbackRequest.getCallbackMetadata().getItem() != null) {
            for (MPesaCallbackRequest.CallbackMetadata.Item item :
                    callbackRequest.getCallbackMetadata().getItem()) {
                if ("MpesaReceiptNumber".equals(item.getName())) {
                    return item.getValue().toString();
                }
            }
        }
        return callbackRequest.getCheckoutRequestID();
    }
}