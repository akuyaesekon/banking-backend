package com.bankingsystem.model;

import jakarta.persistence.*;
import lombok.Data;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "admin_users")
@Data
public class AdminUser {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false, length = 50)
    private String username;

    @Column(nullable = false, length = 255)
    private String passwordHash;

    @Column(unique = true, nullable = false, length = 100)
    private String email;

    @Column(nullable = false, length = 20)
    private String role; // ADMIN, SUPER_ADMIN, SUPPORT, AUDITOR

    private String firstName;
    private String lastName;
    private String phoneNumber;

    private boolean isActive = true;
    private boolean forcePasswordChange = false;

    @CreationTimestamp
    private LocalDateTime createdAt;

    private LocalDateTime lastLoginAt;
    private LocalDateTime passwordChangedAt;

    private String createdBy; // Which admin created this user

    @PrePersist
    protected void onCreate() {
        if (role == null) {
            role = "SUPPORT";
        }
        if (!isActive) {
            isActive = true;
        }
    }
}