package com.bankingsystem.model;

import jakarta.persistence.*;
import lombok.Data;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "wallets")
@Data
public class Wallet {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", unique = true, nullable = false)
    private User user;

    // Fixed: Removed DEFAULT from columnDefinition
    @Column(columnDefinition = "NUMERIC(15,2)", nullable = false)
    private BigDecimal balance = BigDecimal.ZERO;

    @Column(columnDefinition = "NUMERIC(15,2)", nullable = false)
    private BigDecimal availableBalance = BigDecimal.ZERO;

    @Column(columnDefinition = "NUMERIC(15,2)", nullable = false)
    private BigDecimal lockedAmount = BigDecimal.ZERO;

    @CreationTimestamp
    private LocalDateTime createdAt;

    @UpdateTimestamp
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        // Set default values programmatically
        if (balance == null) {
            this.balance = BigDecimal.ZERO;
        }
        if (availableBalance == null) {
            this.availableBalance = BigDecimal.ZERO;
        }
        if (lockedAmount == null) {
            this.lockedAmount = BigDecimal.ZERO;
        }
    }

    // Helper methods remain the same
    public boolean hasSufficientBalance(BigDecimal amount) {
        return availableBalance.compareTo(amount) >= 0;
    }

    public void deductBalance(BigDecimal amount) {
        this.balance = this.balance.subtract(amount);
        this.availableBalance = this.availableBalance.subtract(amount);
    }

    public void addBalance(BigDecimal amount) {
        this.balance = this.balance.add(amount);
        this.availableBalance = this.availableBalance.add(amount);
    }

    public void lockAmount(BigDecimal amount) {
        this.lockedAmount = this.lockedAmount.add(amount);
        this.availableBalance = this.availableBalance.subtract(amount);
    }

    public void unlockAmount(BigDecimal amount) {
        this.lockedAmount = this.lockedAmount.subtract(amount);
        this.availableBalance = this.availableBalance.add(amount);
    }
}