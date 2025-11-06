package com.bankingsystem.service;

import com.bankingsystem.model.Card;
import com.bankingsystem.model.User;
import com.bankingsystem.model.enums.CardType;
import com.bankingsystem.repository.CardRepository;
import com.bankingsystem.repository.UserRepository;
import com.bankingsystem.repository.WalletRepository;
import com.bankingsystem.repository.CreditLedgerRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

@Service
@RequiredArgsConstructor
@Slf4j
public class CardAuthorizationService {

    private final CardRepository cardRepository;
    private final UserRepository userRepository;
    private final WalletRepository walletRepository;
    private final CreditLedgerRepository creditLedgerRepository;

    public Card validateCardForTransaction(String cardNumber) {
        Card card = cardRepository.findByCardNumber(cardNumber)
                .orElseThrow(() -> new RuntimeException("Card not found"));

        if (!card.isValid()) {
            throw new RuntimeException("Card is not valid for transactions");
        }

        User user = card.getUser();
        if (!user.isActive() || user.isSuspended()) {
            throw new RuntimeException("User account is not active");
        }

        return card;
    }

    public boolean authorizePrepaidTransaction(User user, BigDecimal amount) {
        try {
            BigDecimal availableBalance = walletRepository.findAvailableBalanceByUserId(user.getId())
                    .orElseThrow(() -> new RuntimeException("Wallet not found for user"));
            return availableBalance.compareTo(amount) >= 0;
        } catch (Exception e) {
            log.error("Error authorizing prepaid transaction: {}", e.getMessage());
            return false;
        }
    }

    public boolean authorizeCreditTransaction(User user, Card card, BigDecimal amount) {
        try {
            BigDecimal markedUpAmount = amount.multiply(BigDecimal.valueOf(1.10));
            return card.getAvailableCredit().compareTo(markedUpAmount) >= 0;
        } catch (Exception e) {
            log.error("Error authorizing credit transaction: {}", e.getMessage());
            return false;
        }
    }
}