package com.bankingsystem.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class USSDRequest {

    @NotBlank(message = "Phone number is required")
    private String phoneNumber;

    @NotBlank(message = "Session ID is required")
    private String sessionId;

    @NotBlank(message = "Service code is required")
    private String serviceCode;

    private String text; // USSD input text

    private String network; // Mobile network
}