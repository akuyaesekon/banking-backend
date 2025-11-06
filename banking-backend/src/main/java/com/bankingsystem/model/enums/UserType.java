package com.bankingsystem.model.enums;

public enum UserType {
    RIDER("Rider", 5000.00),
    SACCO("SACCO", 50000.00),
    FLEET("Fleet", 100000.00);

    private final String displayName;
    private final double defaultCreditLimit;

    UserType(String displayName, double defaultCreditLimit) {
        this.displayName = displayName;
        this.defaultCreditLimit = defaultCreditLimit;
    }

    public String getDisplayName() {
        return displayName;
    }

    public double getDefaultCreditLimit() {
        return defaultCreditLimit;
    }
}