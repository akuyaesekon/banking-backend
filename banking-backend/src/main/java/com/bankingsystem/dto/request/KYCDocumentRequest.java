package com.bankingsystem.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class KYCDocumentRequest {

    @NotBlank(message = "National ID front image is required")
    private String nationalIdFront; // Base64 encoded image or file path

    @NotBlank(message = "National ID back image is required")
    private String nationalIdBack; // Base64 encoded image or file path

    private String passportPhoto; // Base64 encoded image or file path

    private String proofOfIncome; // Base64 encoded image or file path

    private String businessRegistration; // For SACCO and FLEET users

    private String kraPinCertificate; // For business users
}