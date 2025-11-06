package com.bankingsystem.model;

import com.bankingsystem.model.enums.KYCStatus;
import jakarta.persistence.*;
import lombok.Data;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "kyc_documents")
@Data
public class KYCDocument {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", unique = true, nullable = false)
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 15)
    private KYCStatus status = KYCStatus.PENDING;

    @Column(columnDefinition = "TEXT")
    private String nationalIdFront; // File path or base64

    @Column(columnDefinition = "TEXT")
    private String nationalIdBack; // File path or base64

    @Column(columnDefinition = "TEXT")
    private String passportPhoto; // File path or base64

    @Column(columnDefinition = "TEXT")
    private String proofOfIncome; // File path or base64

    @Column(columnDefinition = "TEXT")
    private String businessRegistration; // For SACCO and FLEET

    @Column(columnDefinition = "TEXT")
    private String kraPinCertificate; // For business users

    private String rejectionReason;

    @CreationTimestamp
    private LocalDateTime submittedAt;

    @UpdateTimestamp
    private LocalDateTime updatedAt;

    private LocalDateTime reviewedAt;
    private String reviewedBy; // Admin username who reviewed

    private String phoneVerificationCode;
    private LocalDateTime phoneVerificationExpiry;
    private boolean phoneVerified = false;

    @PrePersist
    protected void onCreate() {
        if (status == null) {
            status = KYCStatus.PENDING;
        }
        if (submittedAt == null) {
            submittedAt = LocalDateTime.now();
        }
    }
}