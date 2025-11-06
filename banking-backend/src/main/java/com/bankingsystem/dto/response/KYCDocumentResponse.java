package com.bankingsystem.dto.response;

import com.bankingsystem.model.enums.KYCStatus;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class KYCDocumentResponse {
    private Long id;
    private Long userId;
    private KYCStatus status;
    private String nationalIdFront;
    private String nationalIdBack;
    private String passportPhoto;
    private String proofOfIncome;
    private String rejectionReason;
    private LocalDateTime submittedAt;
    private LocalDateTime reviewedAt;
    private String reviewedBy;
}