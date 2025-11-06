package com.bankingsystem.util;

import com.bankingsystem.model.enums.CardType;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.security.SecureRandom;
import java.util.HashSet;
import java.util.Set;

@Component
@Slf4j
public class CardNumberGenerator {

    private final SecureRandom random;
    private final Set<String> generatedNumbers;
    private static final int CARD_NUMBER_LENGTH = 16;

    public CardNumberGenerator() {
        this.random = new SecureRandom();
        this.generatedNumbers = new HashSet<>();
    }

    public String generateCardNumber(CardType cardType) {
        String cardNumber;
        int attempts = 0;
        final int MAX_ATTEMPTS = 100;

        do {
            cardNumber = generateCardNumberInternal(cardType);
            attempts++;

            if (attempts > MAX_ATTEMPTS) {
                throw new RuntimeException("Unable to generate unique card number after " + MAX_ATTEMPTS + " attempts");
            }

        } while (generatedNumbers.contains(cardNumber) || !isValidLuhn(cardNumber));

        generatedNumbers.add(cardNumber);
        log.debug("Generated new card number: {} for type: {}", maskCardNumber(cardNumber), cardType);

        return cardNumber;
    }

    private String generateCardNumberInternal(CardType cardType) {
        StringBuilder cardNumber = new StringBuilder();

        // Add BIN based on card type
        String binPrefix = getBINPrefix(cardType);
        cardNumber.append(binPrefix);

        // Generate remaining digits (excluding check digit)
        int remainingDigits = CARD_NUMBER_LENGTH - binPrefix.length() - 1;
        for (int i = 0; i < remainingDigits; i++) {
            cardNumber.append(random.nextInt(10));
        }

        // Calculate and append Luhn check digit
        String checkDigit = calculateLuhnCheckDigit(cardNumber.toString());
        cardNumber.append(checkDigit);

        return cardNumber.toString();
    }

    private String getBINPrefix(CardType cardType) {
        return switch (cardType) {
            case PREPAID -> Constants.PREPAID_BIN_PREFIX;
            case CREDIT -> Constants.CREDIT_BIN_PREFIX;
        };
    }

    public boolean isValidCardNumber(String cardNumber) {
        if (cardNumber == null || cardNumber.length() != CARD_NUMBER_LENGTH) {
            return false;
        }

        if (!cardNumber.matches("\\d+")) {
            return false;
        }

        return isValidLuhn(cardNumber);
    }

    private boolean isValidLuhn(String cardNumber) {
        int sum = 0;
        boolean alternate = false;

        for (int i = cardNumber.length() - 1; i >= 0; i--) {
            int digit = Character.getNumericValue(cardNumber.charAt(i));

            if (alternate) {
                digit *= 2;
                if (digit > 9) {
                    digit = (digit % 10) + 1;
                }
            }

            sum += digit;
            alternate = !alternate;
        }

        return (sum % 10) == 0;
    }

    private String calculateLuhnCheckDigit(String number) {
        int sum = 0;
        boolean alternate = true;

        for (int i = number.length() - 1; i >= 0; i--) {
            int digit = Character.getNumericValue(number.charAt(i));

            if (alternate) {
                digit *= 2;
                if (digit > 9) {
                    digit = (digit % 10) + 1;
                }
            }

            sum += digit;
            alternate = !alternate;
        }

        int checkDigit = (10 - (sum % 10)) % 10;
        return String.valueOf(checkDigit);
    }

    public String maskCardNumber(String cardNumber) {
        if (cardNumber == null || cardNumber.length() < 8) {
            return cardNumber;
        }

        String firstSix = cardNumber.substring(0, 6);
        String lastFour = cardNumber.substring(cardNumber.length() - 4);

        return firstSix + "******" + lastFour;
    }

    public String formatCardNumber(String cardNumber) {
        if (cardNumber == null || cardNumber.length() != CARD_NUMBER_LENGTH) {
            return cardNumber;
        }

        return String.format("%s %s %s %s",
                cardNumber.substring(0, 4),
                cardNumber.substring(4, 8),
                cardNumber.substring(8, 12),
                cardNumber.substring(12, 16)
        );
    }

    public String generateCVV() {
        return String.format("%03d", random.nextInt(1000));
    }

    public String generateExpiryDate(int yearsFromNow) {
        java.time.YearMonth expiry = java.time.YearMonth.now().plusYears(yearsFromNow);
        return String.format("%02d/%d", expiry.getMonthValue(), expiry.getYear() % 100);
    }

    public boolean isCardExpired(String expiryDate) {
        try {
            String[] parts = expiryDate.split("/");
            int month = Integer.parseInt(parts[0]);
            int year = Integer.parseInt(parts[1]) + 2000; // Convert YY to YYYY

            java.time.YearMonth expiry = java.time.YearMonth.of(year, month);
            return expiry.isBefore(java.time.YearMonth.now());

        } catch (Exception e) {
            log.error("Error parsing expiry date: {}", expiryDate, e);
            return true; // Consider expired if invalid format
        }
    }

    // Method to validate card for transaction
    public boolean validateCardForTransaction(String cardNumber, String expiryDate, String cvv) {
        if (!isValidCardNumber(cardNumber)) {
            log.warn("Invalid card number format: {}", maskCardNumber(cardNumber));
            return false;
        }

        if (isCardExpired(expiryDate)) {
            log.warn("Card expired: {}", expiryDate);
            return false;
        }

        if (cvv == null || cvv.length() != 3 || !cvv.matches("\\d+")) {
            log.warn("Invalid CVV format");
            return false;
        }

        return true;
    }
}