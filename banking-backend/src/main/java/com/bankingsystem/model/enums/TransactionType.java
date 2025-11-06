package com.bankingsystem.model.enums;

public enum TransactionType {
    FUEL_PURCHASE("Fuel Purchase"),
    WALLET_TOPUP("Wallet Top-up"),
    WALLET_DEDUCTION("Wallet Deduction"),
    WALLET_TRANSFER_OUT("Wallet Transfer Out"),
    WALLET_TRANSFER_IN("Wallet Transfer In"),
    LOAN_REPAYMENT("Loan Repayment"),
    FEE("Service Fee"),
    REVERSAL("Transaction Reversal"),
    CARD_ISSUANCE_FEE("Card Issuance Fee"),
    INTEREST_CHARGE("Interest Charge"),
    CREDIT_USAGE("Credit Usage"),
    CREDIT_REPAYMENT("Credit Repayment"),
    MPESA_DEPOSIT("MPesa Deposit"),
    MPESA_WITHDRAWAL("MPesa Withdrawal"),
    BILL_PAYMENT("Bill Payment"),
    AIRTIME_PURCHASE("Airtime Purchase");

    private final String description;

    TransactionType(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }

    @Override
    public String toString() {
        return description;
    }
}