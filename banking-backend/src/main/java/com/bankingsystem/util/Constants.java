package com.bankingsystem.util;

public class Constants {

    // Fee Configuration
    public static final double TOPUP_FEE_PERCENTAGE = 0.10; // 10%
    public static final double CREDIT_MARKUP_PERCENTAGE = 0.10; // 10%
    public static final double TRANSACTION_FEE_FLAT = 0.0; // No flat fee

    // Credit Limits based on user type
    public static final double RIDER_CREDIT_LIMIT = 5000.00;
    public static final double SACCO_CREDIT_LIMIT = 50000.00;
    public static final double FLEET_CREDIT_LIMIT = 100000.00;

    // Minimum income requirements
    public static final double RIDER_MIN_INCOME = 10000.00;
    public static final double SACCO_MIN_INCOME = 50000.00;
    public static final double FLEET_MIN_INCOME = 0.00; // Corporate agreements

    // Response Codes
    public static final String RESPONSE_APPROVED = "00";
    public static final String RESPONSE_INSUFFICIENT_FUNDS = "51";
    public static final String RESPONSE_INVALID_CARD = "14";
    public static final String RESPONSE_SYSTEM_ERROR = "96";
    public static final String RESPONSE_DECLINED = "05";
    public static final String RESPONSE_EXPIRED_CARD = "54";
    public static final String RESPONSE_INVALID_PIN = "55";
    public static final String RESPONSE_TRANSACTION_NOT_PERMITTED = "57";
    public static final String RESPONSE_EXCEEDS_WITHDRAWAL_LIMIT = "61";

    // Transaction Limits
    public static final double MAX_SINGLE_TRANSACTION_AMOUNT = 50000.00;
    public static final double DAILY_TRANSACTION_LIMIT = 100000.00;
    public static final int MAX_DAILY_TRANSACTIONS = 10;

    // BIN Ranges (First 6 digits of card number)
    public static final String PREPAID_BIN_PREFIX = "506099";
    public static final String CREDIT_BIN_PREFIX = "506098";

    // USSD Configuration
    public static final int USSD_SESSION_TIMEOUT_SECONDS = 180;
    public static final int USSD_MAX_MENU_LEVEL = 5;
    public static final String USSD_SERVICE_CODE = "*384#";

    // MPesa Configuration
    public static final String MPESA_PAYBILL = "123456";
    public static final String MPESA_BUSINESS_SHORTCODE = "174379"; // Sandbox
    public static final String MPESA_PASSKEY = "bfb279f9aa9bdbcf158e97dd71a467cd2e0c893059b10f78e6b72ada1ed2c919";

    // Security Configuration
    public static final int PIN_LENGTH = 4;
    public static final int PHONE_VERIFICATION_CODE_LENGTH = 6;
    public static final int PHONE_VERIFICATION_EXPIRY_MINUTES = 10;
    public static final int CARD_EXPIRY_YEARS = 3;

    // Interest Rates
    public static final double DEFAULT_INTEREST_RATE = 1.5; // 1.5% per month
    public static final double PENALTY_INTEREST_RATE = 3.0; // 3% for overdue

    // Credit Rules
    public static final double CREDIT_UTILIZATION_WARNING_THRESHOLD = 0.8; // 80%
    public static final double CREDIT_UTILIZATION_SUSPENSION_THRESHOLD = 1.0; // 100%
    public static final int MIN_DAYS_FOR_CREDIT_LIMIT_INCREASE = 90;

    // Audit Actions
    public static final String AUDIT_USER_REGISTRATION = "USER_REGISTRATION";
    public static final String AUDIT_KYC_SUBMISSION = "KYC_SUBMISSION";
    public static final String AUDIT_CARD_APPLICATION = "CARD_APPLICATION";
    public static final String AUDIT_FUEL_TRANSACTION = "FUEL_TRANSACTION";
    public static final String AUDIT_LOAN_REPAYMENT = "LOAN_REPAYMENT";
    public static final String AUDIT_PDQ_AUTHORIZATION = "PDQ_AUTHORIZATION";
    public static final String AUDIT_MPESA_CALLBACK = "MPESA_CALLBACK";

    // Status Messages
    public static final String STATUS_ACTIVE = "ACTIVE";
    public static final String STATUS_INACTIVE = "INACTIVE";
    public static final String STATUS_SUSPENDED = "SUSPENDED";
    public static final String STATUS_BLOCKED = "BLOCKED";
    public static final String STATUS_PENDING = "PENDING";
    public static final String STATUS_APPROVED = "APPROVED";
    public static final String STATUS_REJECTED = "REJECTED";

    // Error Messages
    public static final String ERROR_INSUFFICIENT_BALANCE = "Insufficient balance";
    public static final String ERROR_INSUFFICIENT_CREDIT = "Insufficient credit limit";
    public static final String ERROR_CARD_NOT_ACTIVE = "Card is not active";
    public static final String ERROR_CARD_BLOCKED = "Card is blocked";
    public static final String ERROR_CARD_EXPIRED = "Card has expired";
    public static final String ERROR_USER_SUSPENDED = "User account is suspended";
    public static final String ERROR_KYC_NOT_APPROVED = "KYC not approved";
    public static final String ERROR_INVALID_PHONE_FORMAT = "Phone number must be in format 254XXXXXXXXX";
    public static final String ERROR_INVALID_AMOUNT = "Amount must be greater than zero";

    // Success Messages
    public static final String SUCCESS_REGISTRATION = "Registration successful";
    public static final String SUCCESS_KYC_SUBMISSION = "KYC documents submitted successfully";
    public static final String SUCCESS_CARD_APPLICATION = "Card application submitted successfully";
    public static final String SUCCESS_TRANSACTION = "Transaction completed successfully";
    public static final String SUCCESS_REPAYMENT = "Loan repayment processed successfully";
    public static final String SUCCESS_TOPUP = "Wallet top-up successful";

    // Date Formats
    public static final String DATE_FORMAT = "yyyy-MM-dd";
    public static final String DATETIME_FORMAT = "yyyy-MM-dd HH:mm:ss";
    public static final String TIMESTAMP_FORMAT = "yyyyMMddHHmmss";

    // Validation Patterns
    public static final String PHONE_REGEX = "^254[0-9]{9}$";
    public static final String EMAIL_REGEX = "^[A-Za-z0-9+_.-]+@(.+)$";
    public static final String NATIONAL_ID_REGEX = "^[0-9]{1,20}$";
    public static final String CARD_NUMBER_REGEX = "^[0-9]{16}$";
    public static final String PIN_REGEX = "^[0-9]{4}$";
}