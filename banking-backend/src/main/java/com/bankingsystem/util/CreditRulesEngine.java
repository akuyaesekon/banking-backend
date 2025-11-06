package com.bankingsystem.util;

import com.bankingsystem.model.enums.UserType;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

@Component
@Slf4j
public class CreditRulesEngine {

    private final Map<UserType, CreditRule> creditRules;

    public CreditRulesEngine() {
        this.creditRules = initializeCreditRules();
    }

    public double calculateCreditLimit(UserType userType, double monthlyIncome) {
        CreditRule rule = creditRules.get(userType);
        if (rule == null) {
            log.warn("No credit rule found for user type: {}", userType);
            return 0.0;
        }

        if (!isEligibleForCredit(userType, monthlyIncome)) {
            return 0.0;
        }

        double calculatedLimit = monthlyIncome * rule.getIncomeMultiplier();
        double finalLimit = Math.min(calculatedLimit, rule.getMaxLimit());

        log.debug("Calculated credit limit for {}: {} (based on income: {})",
                userType, finalLimit, monthlyIncome);

        return finalLimit;
    }

    public boolean isEligibleForCredit(UserType userType, double monthlyIncome) {
        CreditRule rule = creditRules.get(userType);
        if (rule == null) {
            return false;
        }

        boolean eligible = monthlyIncome >= rule.getMinIncome();

        if (!eligible) {
            log.debug("User not eligible for credit. Monthly income: {}, Required: {}",
                    monthlyIncome, rule.getMinIncome());
        }

        return eligible;
    }

    public boolean canIncreaseCreditLimit(UserType userType, double currentLimit,
                                          double requestedLimit, int daysSinceActivation) {
        CreditRule rule = creditRules.get(userType);
        if (rule == null) {
            return false;
        }

        // Check if enough time has passed since activation
        if (daysSinceActivation < Constants.MIN_DAYS_FOR_CREDIT_LIMIT_INCREASE) {
            log.debug("Credit limit increase denied: Minimum {} days not met",
                    Constants.MIN_DAYS_FOR_CREDIT_LIMIT_INCREASE);
            return false;
        }

        // Check if requested limit exceeds maximum for user type
        if (requestedLimit > rule.getMaxLimit()) {
            log.debug("Credit limit increase denied: Requested {} exceeds maximum {}",
                    requestedLimit, rule.getMaxLimit());
            return false;
        }

        // Check if increase is reasonable (not more than 50% increase)
        double maxIncrease = currentLimit * 1.5;
        if (requestedLimit > maxIncrease) {
            log.debug("Credit limit increase denied: Requested {} exceeds 50% increase limit {}",
                    requestedLimit, maxIncrease);
            return false;
        }

        return true;
    }

    public double calculateMarkupAmount(double baseAmount, UserType userType) {
        double markupPercentage = Constants.CREDIT_MARKUP_PERCENTAGE;

        // Apply different markup rates based on user type if needed
        switch (userType) {
            case FLEET:
                // Fleet customers might get better rates
                markupPercentage = 0.08; // 8% for fleet
                break;
            case SACCO:
                markupPercentage = 0.09; // 9% for SACCO
                break;
            case RIDER:
            default:
                markupPercentage = Constants.CREDIT_MARKUP_PERCENTAGE; // 10% for riders
        }

        return baseAmount * markupPercentage;
    }

    public boolean shouldSuspendCredit(double currentDebt, double creditLimit,
                                       int daysOverdue, UserType userType) {
        double utilization = (currentDebt / creditLimit) * 100;

        // Immediate suspension if over limit
        if (utilization >= Constants.CREDIT_UTILIZATION_SUSPENSION_THRESHOLD * 100) {
            log.debug("Credit suspension: Utilization {}% exceeds threshold", utilization);
            return true;
        }

        // Suspension based on overdue days (different thresholds per user type)
        int overdueThreshold = getOverdueThreshold(userType);
        if (daysOverdue >= overdueThreshold) {
            log.debug("Credit suspension: {} days overdue exceeds {} days threshold",
                    daysOverdue, overdueThreshold);
            return true;
        }

        return false;
    }

    public double calculateInterest(double principal, int daysOverdue, UserType userType) {
        double dailyRate = getDailyInterestRate(userType, daysOverdue);
        return principal * dailyRate * daysOverdue;
    }

    private Map<UserType, CreditRule> initializeCreditRules() {
        Map<UserType, CreditRule> rules = new HashMap<>();

        rules.put(UserType.RIDER, new CreditRule(
                Constants.RIDER_MIN_INCOME,
                Constants.RIDER_CREDIT_LIMIT,
                0.5, // 50% of monthly income
                30   // 30 days overdue threshold
        ));

        rules.put(UserType.SACCO, new CreditRule(
                Constants.SACCO_MIN_INCOME,
                Constants.SACCO_CREDIT_LIMIT,
                2.0, // 200% of monthly income
                45   // 45 days overdue threshold
        ));

        rules.put(UserType.FLEET, new CreditRule(
                Constants.FLEET_MIN_INCOME,
                Constants.FLEET_CREDIT_LIMIT,
                5.0, // 500% of monthly income (corporate)
                60   // 60 days overdue threshold
        ));

        return rules;
    }

    private int getOverdueThreshold(UserType userType) {
        CreditRule rule = creditRules.get(userType);
        return rule != null ? rule.getOverdueThreshold() : 30;
    }

    private double getDailyInterestRate(UserType userType, int daysOverdue) {
        double monthlyRate = Constants.DEFAULT_INTEREST_RATE;

        // Apply penalty rate if overdue
        if (daysOverdue > 0) {
            monthlyRate = Constants.PENALTY_INTEREST_RATE;
        }

        // Convert monthly rate to daily rate
        return monthlyRate / 30 / 100; // Divide by 30 days and convert to decimal
    }

    // Inner class to hold credit rules
    private static class CreditRule {
        private final double minIncome;
        private final double maxLimit;
        private final double incomeMultiplier;
        private final int overdueThreshold;

        public CreditRule(double minIncome, double maxLimit, double incomeMultiplier, int overdueThreshold) {
            this.minIncome = minIncome;
            this.maxLimit = maxLimit;
            this.incomeMultiplier = incomeMultiplier;
            this.overdueThreshold = overdueThreshold;
        }

        public double getMinIncome() { return minIncome; }
        public double getMaxLimit() { return maxLimit; }
        public double getIncomeMultiplier() { return incomeMultiplier; }
        public int getOverdueThreshold() { return overdueThreshold; }
    }
}