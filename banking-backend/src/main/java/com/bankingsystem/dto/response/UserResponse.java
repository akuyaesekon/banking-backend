package com.bankingsystem.dto.response;

import com.bankingsystem.model.enums.KYCStatus;
import com.bankingsystem.model.enums.UserType;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class UserResponse {

    private Long id;
    private String phoneNumber;
    private String nationalId;
    private String firstName;
    private String lastName;
    private String email;
    private UserType userType;
    private KYCStatus kycStatus;
    private Double monthlyIncome;
    private boolean isActive;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    // Additional computed fields
    private WalletResponse wallet;
    private CreditInfoResponse creditInfo;
    private boolean hasActiveCard;
}