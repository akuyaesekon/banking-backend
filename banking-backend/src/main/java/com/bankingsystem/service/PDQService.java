package com.bankingsystem.service;

import com.bankingsystem.dto.request.PDQAuthorizationRequest;
import com.bankingsystem.dto.response.PDQResponse;
import com.bankingsystem.model.Card;
import com.bankingsystem.model.User;
import com.bankingsystem.model.enums.CardType;
import com.bankingsystem.repository.CardRepository;
import com.bankingsystem.util.Constants;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Random;

@Service
@RequiredArgsConstructor
@Slf4j
public class PDQService {

    private final CardRepository cardRepository;
    private final CardAuthorizationService cardAuthorizationService;
    private final WalletService walletService;
    private final AuditLogService auditLogService;

    public PDQResponse processAuthorization(PDQAuthorizationRequest request) {
        log.info("Processing PDQ authorization for card: {}, amount: {}",
                request.getCardNumber(), request.getAmount());

        PDQResponse response = new PDQResponse();
        response.setCardNumber(request.getCardNumber());
        response.setAmount(request.getAmount().toString());
        response.setMerchantId(request.getMerchantId());
        response.setTerminalId(request.getTerminalId());
        response.setTransactionReference(request.getTransactionReference());
        response.setTimestamp(LocalDateTime.now().toString());

        try {
            // Use CardAuthorizationService for validation
            Card card = cardAuthorizationService.validateCardForTransaction(request.getCardNumber());
            User user = card.getUser();

            // Process based on card type using CardAuthorizationService
            boolean authorized = false;
            if (card.getCardType() == CardType.PREPAID) {
                authorized = cardAuthorizationService.authorizePrepaidTransaction(user, request.getAmount());
            } else {
                authorized = cardAuthorizationService.authorizeCreditTransaction(user, card, request.getAmount());
            }

            if (authorized) {
                response.setStatus("APPROVED");
                response.setResponseCode(Constants.RESPONSE_APPROVED);
                response.setResponseMessage("Approved");
                response.setAuthorizationCode(generateAuthorizationCode());

                // Lock the amount for prepaid transactions
                if (card.getCardType() == CardType.PREPAID) {
                    walletService.lockWalletAmount(user.getId(), request.getAmount());
                }

                logSuccessfulAuthorization(request, response);
            } else {
                response.setStatus("DECLINED");
                response.setResponseCode(Constants.RESPONSE_INSUFFICIENT_FUNDS);
                response.setResponseMessage("Insufficient funds");
                logFailedAuthorization(request, response, "Insufficient funds");
            }

        } catch (Exception e) {
            log.error("PDQ authorization error: {}", e.getMessage(), e);
            response.setStatus("DECLINED");
            response.setResponseCode(Constants.RESPONSE_SYSTEM_ERROR);
            response.setResponseMessage("System error");
            logFailedAuthorization(request, response, "System error: " + e.getMessage());
        }

        return response;
    }

    public PDQResponse completeTransaction(String transactionId, String authorizationCode) {
        PDQResponse response = new PDQResponse();
        response.setTransactionId(transactionId);
        response.setAuthorizationCode(authorizationCode);
        response.setStatus("COMPLETED");
        response.setResponseCode(Constants.RESPONSE_APPROVED);
        response.setResponseMessage("Transaction completed successfully");
        return response;
    }

    public PDQResponse voidTransaction(String transactionId) {
        PDQResponse response = new PDQResponse();
        response.setTransactionId(transactionId);
        response.setStatus("VOIDED");
        response.setResponseCode(Constants.RESPONSE_APPROVED);
        response.setResponseMessage("Transaction voided successfully");
        return response;
    }

    public PDQResponse getTransactionStatus(String transactionId) {
        PDQResponse response = new PDQResponse();
        response.setTransactionId(transactionId);
        response.setStatus("COMPLETED");
        return response;
    }

    public void processBatchSettlement() {
        log.info("Processing batch settlement");
    }

    private String generateAuthorizationCode() {
        Random random = new Random();
        return String.format("%06d", random.nextInt(1000000));
    }

    private void logSuccessfulAuthorization(PDQAuthorizationRequest request, PDQResponse response) {
        auditLogService.logAction("PDQ_AUTHORIZATION_APPROVED",
                String.format("PDQ authorization approved: Card=%s, Amount=%s, AuthCode=%s",
                        request.getCardNumber(), request.getAmount(), response.getAuthorizationCode()),
                getCardUserPhone(request.getCardNumber()), null, "PDQ", null, true);
    }

    private void logFailedAuthorization(PDQAuthorizationRequest request, PDQResponse response, String reason) {
        auditLogService.logAction("PDQ_AUTHORIZATION_DECLINED",
                String.format("PDQ authorization declined: Card=%s, Amount=%s, Reason=%s",
                        request.getCardNumber(), request.getAmount(), reason),
                getCardUserPhone(request.getCardNumber()), null, "PDQ", null, false);
    }

    private String getCardUserPhone(String cardNumber) {
        try {
            Card card = cardRepository.findByCardNumber(cardNumber).orElse(null);
            return card != null ? card.getUser().getPhoneNumber() : "UNKNOWN";
        } catch (Exception e) {
            return "UNKNOWN";
        }
    }
}