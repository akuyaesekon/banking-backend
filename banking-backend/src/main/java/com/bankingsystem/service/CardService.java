package com.bankingsystem.service;

import com.bankingsystem.dto.request.CardApplicationRequest;
import com.bankingsystem.dto.response.CardResponse;
import com.bankingsystem.model.Card;
import com.bankingsystem.model.User;
import com.bankingsystem.model.enums.CardType;
import com.bankingsystem.model.enums.KYCStatus;
import com.bankingsystem.repository.CardRepository;
import com.bankingsystem.repository.UserRepository;
import com.bankingsystem.util.CardNumberGenerator;
import com.bankingsystem.util.CreditRulesEngine;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class CardService {

    private final CardRepository cardRepository;
    private final UserRepository userRepository;
    private final BankIntegrationService bankIntegrationService;
    private final CreditRulesEngine creditRulesEngine;
    private final CardNumberGenerator cardNumberGenerator;
    private final AuditLogService auditLogService;

    @Transactional
    public CardResponse applyForCard(CardApplicationRequest request) {
        User user = userRepository.findById(request.getUserId())
                .orElseThrow(() -> new RuntimeException("User not found"));

        // Validate KYC status
        if (user.getKycStatus() != KYCStatus.APPROVED) {
            throw new RuntimeException("KYC must be approved to apply for a card");
        }

        // Validate user is active and not suspended
        if (!user.isActive() || user.isSuspended()) {
            throw new RuntimeException("User account is not active");
        }

        // Check if user already has an active card of same type
        List<Card> userCards = cardRepository.findByUser(user);
        boolean hasActiveCard = userCards.stream()
                .anyMatch(card -> card.getCardType() == request.getCardType() && card.isActive() && !card.isBlocked());

        if (hasActiveCard) {
            throw new RuntimeException("User already has an active " + request.getCardType() + " card");
        }

        // Generate card number
        String cardNumber = cardNumberGenerator.generateCardNumber(request.getCardType());

        // Create card entity
        Card card = new Card();
        card.setUser(user);
        card.setCardNumber(cardNumber);
        card.setCardType(request.getCardType());
        card.setLastFourDigits(cardNumber.substring(cardNumber.length() - 4));
        card.setExpiresAt(LocalDateTime.now().plusYears(3));

        // Set credit limit for credit cards
        if (request.getCardType() == CardType.CREDIT) {
            BigDecimal creditLimit = determineCreditLimit(user, request.getRequestedCreditLimit());
            card.setCreditLimit(creditLimit);
            card.setAvailableCredit(creditLimit);
        }

        Card savedCard = cardRepository.save(card);

        // Send card creation request to bank
        boolean bankRequestSent = bankIntegrationService.sendCardCreationRequest(
                user.getId().toString(),
                request.getCardType().toString(),
                savedCard.getCardNumber(),
                card.getCreditLimit() != null ? card.getCreditLimit().doubleValue() : 0.0
        );

        if (!bankRequestSent) {
            log.warn("Failed to send card creation request to bank for card: {}", savedCard.getCardNumber());
        }

        auditLogService.logAction("CARD_APPLICATION",
                String.format("Card application submitted: %s, Type: %s",
                        user.getPhoneNumber(), request.getCardType()),
                user.getPhoneNumber(), null, "CARD", savedCard.getId(), true);

        return mapToCardResponse(savedCard);
    }

    public List<CardResponse> getUserCards(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        return cardRepository.findByUser(user).stream()
                .map(this::mapToCardResponse)
                .collect(Collectors.toList());
    }

    public CardResponse getCardById(Long cardId) {
        Card card = cardRepository.findById(cardId)
                .orElseThrow(() -> new RuntimeException("Card not found"));
        return mapToCardResponse(card);
    }

    public CardResponse getCardByNumber(String cardNumber) {
        Card card = cardRepository.findByCardNumber(cardNumber)
                .orElseThrow(() -> new RuntimeException("Card not found"));
        return mapToCardResponse(card);
    }

    @Transactional
    public void activateCard(Long cardId) {
        Card card = cardRepository.findById(cardId)
                .orElseThrow(() -> new RuntimeException("Card not found"));

        if (card.isActive()) {
            throw new RuntimeException("Card is already active");
        }

        if (card.isBlocked()) {
            throw new RuntimeException("Cannot activate blocked card");
        }

        card.setActive(true);
        card.setActivatedAt(LocalDateTime.now());
        cardRepository.save(card);

        auditLogService.logAction("CARD_ACTIVATION",
                String.format("Card activated: %s", card.getMaskedCardNumber()),
                card.getUser().getPhoneNumber(), null, "CARD", card.getId(), true);
    }

    @Transactional
    public void deactivateCard(Long cardId) {
        Card card = cardRepository.findById(cardId)
                .orElseThrow(() -> new RuntimeException("Card not found"));

        card.setActive(false);
        cardRepository.save(card);

        auditLogService.logAction("CARD_DEACTIVATION",
                String.format("Card deactivated: %s", card.getMaskedCardNumber()),
                card.getUser().getPhoneNumber(), null, "CARD", card.getId(), true);
    }

    @Transactional
    public void blockCard(Long cardId) {
        Card card = cardRepository.findById(cardId)
                .orElseThrow(() -> new RuntimeException("Card not found"));

        card.setBlocked(true);
        cardRepository.save(card);

        auditLogService.logAction("CARD_BLOCK",
                String.format("Card blocked: %s", card.getMaskedCardNumber()),
                card.getUser().getPhoneNumber(), null, "CARD", card.getId(), true);
    }

    @Transactional
    public void unblockCard(Long cardId) {
        Card card = cardRepository.findById(cardId)
                .orElseThrow(() -> new RuntimeException("Card not found"));

        card.setBlocked(false);
        cardRepository.save(card);

        auditLogService.logAction("CARD_UNBLOCK",
                String.format("Card unblocked: %s", card.getMaskedCardNumber()),
                card.getUser().getPhoneNumber(), null, "CARD", card.getId(), true);
    }

    @Transactional
    public void updateCreditLimit(Long cardId, Double newLimit) {
        Card card = cardRepository.findById(cardId)
                .orElseThrow(() -> new RuntimeException("Card not found"));

        if (card.getCardType() != CardType.CREDIT) {
            throw new RuntimeException("Only credit cards have credit limits");
        }

        BigDecimal newCreditLimit = BigDecimal.valueOf(newLimit);
        card.setCreditLimit(newCreditLimit);
        card.setAvailableCredit(newCreditLimit.subtract(
                card.getCreditLimit().subtract(card.getAvailableCredit())
        ));

        cardRepository.save(card);

        auditLogService.logAction("CREDIT_LIMIT_UPDATE",
                String.format("Credit limit updated: %s, New Limit: %s",
                        card.getMaskedCardNumber(), newLimit),
                card.getUser().getPhoneNumber(), null, "CARD", card.getId(), true);
    }

    public CardResponse getCardDetails(Long cardId) {
        Card card = cardRepository.findById(cardId)
                .orElseThrow(() -> new RuntimeException("Card not found"));
        return mapToCardResponse(card);
    }

    private BigDecimal determineCreditLimit(User user, Double requestedLimit) {
        if (requestedLimit != null) {
            // Validate requested limit against user's eligibility
            double maxEligibleLimit = creditRulesEngine.calculateCreditLimit(
                    user.getUserType(),
                    user.getMonthlyIncome() != null ? user.getMonthlyIncome() : 0.0
            );

            if (requestedLimit > maxEligibleLimit) {
                throw new RuntimeException("Requested credit limit exceeds maximum eligible limit");
            }
            return BigDecimal.valueOf(requestedLimit);
        } else {
            // Use default limit based on user type and income
            double defaultLimit = creditRulesEngine.calculateCreditLimit(
                    user.getUserType(),
                    user.getMonthlyIncome() != null ? user.getMonthlyIncome() : 0.0
            );
            return BigDecimal.valueOf(defaultLimit);
        }
    }

    private CardResponse mapToCardResponse(Card card) {
        CardResponse response = new CardResponse();
        response.setId(card.getId());
        response.setUserId(card.getUser().getId());
        response.setCardNumber(card.getCardNumber());
        response.setCardReference(card.getCardReference());
        response.setCardType(card.getCardType());
        response.setCreditLimit(card.getCreditLimit());
        response.setAvailableCredit(card.getAvailableCredit());
        response.setActive(card.isActive());
        response.setCreatedAt(card.getCreatedAt());
        response.setExpiresAt(card.getExpiresAt());
        response.setStatus(determineCardStatus(card));
        return response;
    }

    private String determineCardStatus(Card card) {
        if (card.isBlocked()) return "BLOCKED";
        if (!card.isActive()) return "INACTIVE";
        if (card.getExpiresAt().isBefore(LocalDateTime.now())) return "EXPIRED";
        return "ACTIVE";
    }
}