package com.bankingsystem.model;

import com.bankingsystem.model.enums.CardType;
import jakarta.persistence.*;
import lombok.Data;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "cards", indexes = {
        @Index(name = "idx_card_number", columnList = "cardNumber"),
        @Index(name = "idx_card_reference", columnList = "cardReference"),
        @Index(name = "idx_card_user", columnList = "user_id")
})
@Data
public class Card {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(unique = true, nullable = false, length = 16)
    private String cardNumber;

    @Column(unique = true, length = 50)
    private String cardReference;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private CardType cardType;

    // Fixed: Removed DEFAULT from columnDefinition
    @Column(columnDefinition = "NUMERIC(15,2)")
    private BigDecimal creditLimit = BigDecimal.ZERO;

    @Column(columnDefinition = "NUMERIC(15,2)")
    private BigDecimal availableCredit = BigDecimal.ZERO;

    private boolean isActive = false;
    private boolean isBlocked = false;

    @CreationTimestamp
    private LocalDateTime createdAt;

    private LocalDateTime activatedAt;
    private LocalDateTime expiresAt;

    private String binRange;
    private String lastFourDigits;

    @PrePersist
    protected void onCreate() {
        if (lastFourDigits == null && cardNumber != null && cardNumber.length() >= 4) {
            this.lastFourDigits = cardNumber.substring(cardNumber.length() - 4);
        }
        if (expiresAt == null) {
            this.expiresAt = LocalDateTime.now().plusYears(3);
        }
        // Set default values programmatically
        if (creditLimit == null) {
            this.creditLimit = BigDecimal.ZERO;
        }
        if (availableCredit == null) {
            this.availableCredit = BigDecimal.ZERO;
        }
    }

    public boolean isValid() {
        return isActive && !isBlocked && expiresAt.isAfter(LocalDateTime.now());
    }

    public String getMaskedCardNumber() {
        if (cardNumber == null || cardNumber.length() < 8) {
            return cardNumber;
        }
        return "**** **** **** " + lastFourDigits;
    }
}