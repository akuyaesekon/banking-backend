package com.bankingsystem.model;

import jakarta.persistence.*;
import lombok.Data;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "credit_ledger")
@Data
public class CreditLedger {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", unique = true, nullable = false)
    private User user;

    // Fixed: Removed DEFAULT from columnDefinition
    @Column(columnDefinition = "NUMERIC(15,2)", nullable = false)
    private BigDecimal currentDebt = BigDecimal.ZERO;

    @Column(columnDefinition = "NUMERIC(15,2)", nullable = false)
    private BigDecimal creditLimit = BigDecimal.ZERO;

    @Column(columnDefinition = "NUMERIC(15,2)", nullable = false)
    private BigDecimal availableCredit = BigDecimal.ZERO;

    @Column(columnDefinition = "NUMERIC(5,2)", nullable = false)
    private BigDecimal interestRate = BigDecimal.valueOf(1.5);

    private boolean isSuspended = false;
    private LocalDateTime suspensionLiftedAt;

    @CreationTimestamp
    private LocalDateTime createdAt;

    @UpdateTimestamp
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        // Set default values programmatically
        if (currentDebt == null) {
            this.currentDebt = BigDecimal.ZERO;
        }
        if (creditLimit == null) {
            this.creditLimit = BigDecimal.ZERO;
        }
        if (availableCredit == null) {
            this.availableCredit = this.creditLimit;
        }
        if (interestRate == null) {
            this.interestRate = BigDecimal.valueOf(1.5);
        }
    }

    // Helper methods remain the same
    public boolean canBorrow(BigDecimal amount) {
        return !isSuspended && availableCredit.compareTo(amount) >= 0;
    }

    public void addDebt(BigDecimal amount) {
        this.currentDebt = this.currentDebt.add(amount);
        this.availableCredit = this.creditLimit.subtract(this.currentDebt);
    }

    public void reduceDebt(BigDecimal amount) {
        this.currentDebt = this.currentDebt.subtract(amount);
        if (this.currentDebt.compareTo(BigDecimal.ZERO) < 0) {
            this.currentDebt = BigDecimal.ZERO;
        }
        this.availableCredit = this.creditLimit.subtract(this.currentDebt);
    }

    public void setCreditLimit(BigDecimal newLimit) {
        this.creditLimit = newLimit;
        this.availableCredit = newLimit.subtract(this.currentDebt);
    }
}