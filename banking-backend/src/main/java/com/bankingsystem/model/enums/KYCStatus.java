package com.bankingsystem.model.enums;

public enum KYCStatus {
    PENDING("Pending Verification"),
    UNDER_REVIEW("Under Review"),
    APPROVED("Approved"),
    REJECTED("Rejected"),
    EXPIRED("Expired");

    private final String description;

    KYCStatus(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }
}