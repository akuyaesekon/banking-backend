package com.bankingsystem.model;

import jakarta.persistence.*;
import lombok.Data;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "audit_logs", indexes = {
        @Index(name = "idx_audit_timestamp", columnList = "timestamp"),
        @Index(name = "idx_audit_user", columnList = "userPhone"),
        @Index(name = "idx_audit_action", columnList = "action")
})
@Data
public class AuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 50)
    private String action; // CREATE_USER, UPDATE_CARD, PROCESS_TRANSACTION, etc.

    @Column(length = 255)
    private String description;

    @Column(length = 12)
    private String userPhone; // Phone number of affected user

    @Column(length = 50)
    private String adminUser; // Admin who performed action

    @Column(columnDefinition = "TEXT")
    private String requestData; // JSON of request data

    @Column(columnDefinition = "TEXT")
    private String responseData; // JSON of response data

    @Column(nullable = false)
    private String resourceType; // USER, CARD, TRANSACTION, etc.

    private Long resourceId; // ID of the affected resource

    @Column(nullable = false)
    private boolean success = true;

    @Column(length = 10)
    private String responseCode;

    @Column(length = 255)
    private String errorMessage;

    @Column(length = 45)
    private String ipAddress;

    @Column(length = 255)
    private String userAgent;

    @CreationTimestamp
    private LocalDateTime timestamp;

    @PrePersist
    protected void onCreate() {
        if (timestamp == null) {
            timestamp = LocalDateTime.now();
        }
    }
}