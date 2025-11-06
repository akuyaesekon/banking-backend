package com.bankingsystem.model.enums;

public enum CardType {
    PREPAID("Prepaid Card"),
    CREDIT("Credit Card");

    private final String description;

    CardType(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }
}