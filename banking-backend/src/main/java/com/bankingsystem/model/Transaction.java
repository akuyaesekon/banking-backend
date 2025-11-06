package com.bankingsystem.model;

import com.bankingsystem.model.enums.TransactionStatus;
import com.bankingsystem.model.enums.TransactionType;
import jakarta.persistence.*;
import lombok.Data;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "transactions", indexes = {
        @Index(name = "idx_transaction_user", columnList = "user_id"),
        @Index(name = "idx_transaction_card", columnList = "cardNumber"),
        @Index(name = "idx_transaction_date", columnList = "createdAt"),
        @Index(name = "idx_transaction_reference", columnList = "reference")
})
@Data
public class Transaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false, length = 50)
    private String transactionId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(length = 16)
    private String cardNumber;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TransactionType type;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 15)
    private TransactionStatus status = TransactionStatus.PENDING;

    // Fixed: Removed DEFAULT from columnDefinition
    @Column(columnDefinition = "NUMERIC(15,2)", nullable = false)
    private BigDecimal amount;

    @Column(columnDefinition = "NUMERIC(15,2)", nullable = false)
    private BigDecimal fee = BigDecimal.ZERO;

    @Column(columnDefinition = "NUMERIC(15,2)", nullable = false)
    private BigDecimal netAmount;

    @Column(columnDefinition = "NUMERIC(15,2)")
    private BigDecimal balanceBefore;

    @Column(columnDefinition = "NUMERIC(15,2)")
    private BigDecimal balanceAfter;

    @Column(length = 255)
    private String description;

    @Column(unique = true, length = 50)
    private String reference;

    @Column(length = 50)
    private String merchantId;

    @Column(length = 50)
    private String terminalId;

    @Column(length = 100)
    private String location;

    @Column(length = 20)
    private String fuelType;

    @Column(length = 20)
    private String vehicleRegistration;

    @Column(length = 10)
    private String authorizationCode;

    @CreationTimestamp
    private LocalDateTime createdAt;

    private LocalDateTime completedAt;

    @Column(columnDefinition = "TEXT")
    private String failureReason;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reversal_of_id")
    private Transaction reversalOf;

    @PrePersist
    protected void onCreate() {
        if (transactionId == null) {
            this.transactionId = generateTransactionId();
        }
        if (netAmount == null) {
            this.netAmount = this.amount.subtract(this.fee);
        }
        if (status == null) {
            this.status = TransactionStatus.PENDING;
        }
        // Set default values programmatically
        if (fee == null) {
            this.fee = BigDecimal.ZERO;
        }
    }

    private String generateTransactionId() {
        return "TXN" + System.currentTimeMillis() + (int)(Math.random() * 1000);
    }

    public boolean isSuccessful() {
        return status == TransactionStatus.COMPLETED;
    }

    public String getMaskedCardNumber() {
        if (cardNumber == null || cardNumber.length() < 8) {
            return cardNumber;
        }
        return "**** **** **** " + cardNumber.substring(cardNumber.length() - 4);
    }
}