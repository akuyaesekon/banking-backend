package com.bankingsystem.util;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;

@Component
@Slf4j
public class MPesaUtil {

    private final RestTemplate restTemplate;

    @Value("${app.mpesa.consumer-key:}")
    private String consumerKey;

    @Value("${app.mpesa.consumer-secret:}")
    private String consumerSecret;

    @Value("${app.mpesa.paybill:}")
    private String paybill;

    @Value("${app.mpesa.initiator-name:}")
    private String initiatorName;

    @Value("${app.mpesa.security-credential:}")
    private String securityCredential;

    @Value("${app.mpesa.callback-url:}")
    private String callbackUrl;

    public MPesaUtil(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    public boolean sendVerificationCode(String phoneNumber, String verificationCode) {
        try {
            // In a real implementation, this would integrate with an SMS gateway
            // For now, we'll log the verification code
            log.info("SMS Verification - Phone: {}, Code: {}", phoneNumber, verificationCode);

            // Simulate SMS sending delay
            Thread.sleep(100);

            return true;

        } catch (Exception e) {
            log.error("Error sending verification code to {}: {}", phoneNumber, e.getMessage());
            return false;
        }
    }

    public String generateSTKPushRequest(String phoneNumber, BigDecimal amount, String accountReference) {
        try {
            String accessToken = getAccessToken();
            if (accessToken == null) {
                throw new RuntimeException("Failed to obtain MPesa access token");
            }

            String timestamp = getCurrentTimestamp();
            String password = generatePassword(timestamp);

            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("BusinessShortCode", paybill);
            requestBody.put("Password", password);
            requestBody.put("Timestamp", timestamp);
            requestBody.put("TransactionType", "CustomerPayBillOnline");
            requestBody.put("Amount", amount.intValue());
            requestBody.put("PartyA", phoneNumber);
            requestBody.put("PartyB", paybill);
            requestBody.put("PhoneNumber", phoneNumber);
            requestBody.put("CallBackURL", callbackUrl);
            requestBody.put("AccountReference", accountReference);
            requestBody.put("TransactionDesc", "Payment for " + accountReference);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.setBearerAuth(accessToken);

            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(requestBody, headers);

            ResponseEntity<Map> response = restTemplate.exchange(
                    getSTKPushUrl(),
                    HttpMethod.POST,
                    entity,
                    Map.class
            );

            if (response.getStatusCode() == HttpStatus.OK) {
                Map<String, Object> responseBody = response.getBody();
                if (responseBody != null && "0".equals(responseBody.get("ResponseCode"))) {
                    log.info("STK Push initiated successfully for {}: {}", phoneNumber, amount);
                    return (String) responseBody.get("CheckoutRequestID");
                } else {
                    log.error("STK Push failed: {}", responseBody);
                    throw new RuntimeException("STK Push initiation failed");
                }
            } else {
                log.error("STK Push HTTP error: {}", response.getStatusCode());
                throw new RuntimeException("STK Push HTTP error: " + response.getStatusCode());
            }

        } catch (Exception e) {
            log.error("Error generating STK Push request: {}", e.getMessage());
            throw new RuntimeException("Failed to initiate STK Push: " + e.getMessage());
        }
    }

    public boolean validateCallbackSignature(String signature, String timestamp, String nonce, String body) {
        try {
            // In a real implementation, validate the MPesa callback signature
            // For now, we'll return true for development
            log.debug("Validating MPesa callback signature: {}", signature);
            return true;

        } catch (Exception e) {
            log.error("Error validating MPesa callback signature: {}", e.getMessage());
            return false;
        }
    }

    public Map<String, String> parseCallbackResult(String callbackData) {
        try {
            // Parse MPesa callback result
            // This is a simplified implementation
            Map<String, String> result = new HashMap<>();

            // Extract key fields from callback data
            // In real implementation, parse the actual MPesa callback JSON

            result.put("resultCode", "0");
            result.put("resultDesc", "The service request is processed successfully.");
            result.put("amount", "100");
            result.put("phoneNumber", "254712345678");
            result.put("transactionId", "TEST123456");

            return result;

        } catch (Exception e) {
            log.error("Error parsing MPesa callback: {}", e.getMessage());
            throw new RuntimeException("Failed to parse MPesa callback");
        }
    }

    public String formatPhoneNumber(String phoneNumber) {
        if (phoneNumber == null) {
            return null;
        }

        // Remove any non-digit characters
        String cleaned = phoneNumber.replaceAll("\\D", "");

        // Ensure it starts with 254
        if (cleaned.startsWith("0")) {
            cleaned = "254" + cleaned.substring(1);
        } else if (cleaned.startsWith("7") || cleaned.startsWith("1")) {
            cleaned = "254" + cleaned;
        }

        // Validate final format
        if (!cleaned.matches(Constants.PHONE_REGEX)) {
            throw new IllegalArgumentException("Invalid phone number format: " + phoneNumber);
        }

        return cleaned;
    }

    public boolean isValidPhoneNumber(String phoneNumber) {
        if (phoneNumber == null) {
            return false;
        }

        try {
            String formatted = formatPhoneNumber(phoneNumber);
            return formatted.matches(Constants.PHONE_REGEX);
        } catch (Exception e) {
            return false;
        }
    }

    public String generateTransactionReference() {
        return "MPESA" + System.currentTimeMillis() + (int)(Math.random() * 1000);
    }

    private String getAccessToken() {
        try {
            String credentials = consumerKey + ":" + consumerSecret;
            String encodedCredentials = Base64.getEncoder().encodeToString(credentials.getBytes());

            HttpHeaders headers = new HttpHeaders();
            headers.set("Authorization", "Basic " + encodedCredentials);

            HttpEntity<String> entity = new HttpEntity<>(headers);

            ResponseEntity<Map> response = restTemplate.exchange(
                    getOAuthUrl(),
                    HttpMethod.GET,
                    entity,
                    Map.class
            );

            if (response.getStatusCode() == HttpStatus.OK) {
                Map<String, Object> responseBody = response.getBody();
                if (responseBody != null && responseBody.containsKey("access_token")) {
                    return (String) responseBody.get("access_token");
                }
            }

            log.error("Failed to get access token: {}", response.getStatusCode());
            return null;

        } catch (Exception e) {
            log.error("Error getting MPesa access token: {}", e.getMessage());
            return null;
        }
    }

    private String getCurrentTimestamp() {
        return LocalDateTime.now().format(DateTimeFormatter.ofPattern(Constants.TIMESTAMP_FORMAT));
    }

    private String generatePassword(String timestamp) {
        String data = paybill + Constants.MPESA_PASSKEY + timestamp;
        return Base64.getEncoder().encodeToString(data.getBytes(StandardCharsets.UTF_8));
    }

    private String getSTKPushUrl() {
        // Use sandbox URL for development, production URL for production
        return "https://sandbox.safaricom.co.ke/mpesa/stkpush/v1/processrequest";
    }

    private String getOAuthUrl() {
        return "https://sandbox.safaricom.co.ke/oauth/v1/generate?grant_type=client_credentials";
    }

    // Utility method to calculate fee for a given amount
    public BigDecimal calculateMPesaFee(BigDecimal amount) {
        // MPesa fee structure (simplified)
        if (amount.compareTo(BigDecimal.valueOf(100)) <= 0) {
            return BigDecimal.ZERO;
        } else if (amount.compareTo(BigDecimal.valueOf(500)) <= 0) {
            return BigDecimal.valueOf(10);
        } else if (amount.compareTo(BigDecimal.valueOf(1000)) <= 0) {
            return BigDecimal.valueOf(25);
        } else if (amount.compareTo(BigDecimal.valueOf(1500)) <= 0) {
            return BigDecimal.valueOf(35);
        } else if (amount.compareTo(BigDecimal.valueOf(2500)) <= 0) {
            return BigDecimal.valueOf(50);
        } else if (amount.compareTo(BigDecimal.valueOf(3500)) <= 0) {
            return BigDecimal.valueOf(65);
        } else if (amount.compareTo(BigDecimal.valueOf(5000)) <= 0) {
            return BigDecimal.valueOf(75);
        } else if (amount.compareTo(BigDecimal.valueOf(7500)) <= 0) {
            return BigDecimal.valueOf(85);
        } else if (amount.compareTo(BigDecimal.valueOf(10000)) <= 0) {
            return BigDecimal.valueOf(95);
        } else if (amount.compareTo(BigDecimal.valueOf(15000)) <= 0) {
            return BigDecimal.valueOf(100);
        } else if (amount.compareTo(BigDecimal.valueOf(20000)) <= 0) {
            return BigDecimal.valueOf(105);
        } else if (amount.compareTo(BigDecimal.valueOf(35000)) <= 0) {
            return BigDecimal.valueOf(110);
        } else if (amount.compareTo(BigDecimal.valueOf(50000)) <= 0) {
            return BigDecimal.valueOf(115);
        } else if (amount.compareTo(BigDecimal.valueOf(150000)) <= 0) {
            return BigDecimal.valueOf(120);
        } else {
            return BigDecimal.valueOf(150); // Maximum fee
        }
    }

    // Method to validate transaction amount limits
    public boolean isValidTransactionAmount(BigDecimal amount) {
        return amount.compareTo(BigDecimal.ONE) >= 0 &&
                amount.compareTo(BigDecimal.valueOf(150000)) <= 0;
    }
}