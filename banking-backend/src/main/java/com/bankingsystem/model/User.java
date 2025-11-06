package com.bankingsystem.model;

import com.bankingsystem.model.enums.KYCStatus;
import com.bankingsystem.model.enums.UserType;
import jakarta.persistence.*;
import lombok.Data;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "users", indexes = {
        @Index(name = "idx_user_phone", columnList = "phoneNumber"),
        @Index(name = "idx_user_national_id", columnList = "nationalId"),
        @Index(name = "idx_user_kyc_status", columnList = "kycStatus")
})
@Data
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false, length = 12)
    private String phoneNumber;

    @Column(unique = true, nullable = false, length = 20)
    private String nationalId;

    @Column(nullable = false, length = 50)
    private String firstName;

    @Column(nullable = false, length = 50)
    private String lastName;

    @Column(length = 100)
    private String email;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private UserType userType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 15)
    private KYCStatus kycStatus = KYCStatus.PENDING;

    // Fix this field - use columnDefinition for Double as well
    @Column(columnDefinition = "NUMERIC(12,2)")
    private Double monthlyIncome;

    @Column(nullable = false)
    private String pinHash;

    private boolean isActive = true;
    private boolean isSuspended = false;

    @CreationTimestamp
    private LocalDateTime createdAt;

    @UpdateTimestamp
    private LocalDateTime updatedAt;

    private LocalDateTime lastLoginAt;

    @PrePersist
    protected void onCreate() {
        if (kycStatus == null) {
            kycStatus = KYCStatus.PENDING;
        }
        if (!isActive) {
            isActive = true;
        }
    }
}