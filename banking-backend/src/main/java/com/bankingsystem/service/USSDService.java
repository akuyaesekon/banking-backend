package com.bankingsystem.service;

import com.bankingsystem.dto.request.USSDRequest;
import com.bankingsystem.dto.response.USSDResponse;
import com.bankingsystem.model.User;
import com.bankingsystem.model.Wallet;
import com.bankingsystem.model.CreditLedger;
import com.bankingsystem.model.Transaction;
import com.bankingsystem.repository.UserRepository;
import com.bankingsystem.repository.WalletRepository;
import com.bankingsystem.repository.CreditLedgerRepository;
import com.bankingsystem.repository.TransactionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class USSDService {

    private final UserRepository userRepository;
    private final WalletRepository walletRepository;
    private final CreditLedgerRepository creditLedgerRepository;
    private final TransactionRepository transactionRepository;
    private final MPesaService mPesaService;
    private final CardService cardService;
    private final AuditLogService auditLogService;

    public USSDResponse processRequest(USSDRequest request) {
        log.info("Processing USSD request: phone={}, text={}",
                request.getPhoneNumber(), request.getText());

        String[] inputParts = request.getText().split("\\*");
        int inputLength = inputParts.length;

        try {
            if (inputLength == 0 || (inputLength == 1 && inputParts[0].isEmpty())) {
                return showMainMenu(request);
            }

            switch (inputParts[0]) {
                case "1":
                    return handleRegistration(request, inputParts);
                case "2":
                    return handleCardApplication(request, inputParts);
                case "3":
                    return handleBalanceCheck(request, inputParts);
                case "4":
                    return handleLoanRepayment(request, inputParts);
                case "5":
                    return handleFuelHistory(request, inputParts);
                default:
                    return showMainMenu(request);
            }
        } catch (Exception e) {
            log.error("Error processing USSD request: {}", e.getMessage(), e);
            return USSDResponse.endSession(
                    "Sorry, an error occurred. Please try again later.",
                    request.getSessionId()
            );
        }
    }

    public String getUSSDMenu() {
        return "1. Register\n2. Apply for Card\n3. Check Balance\n4. Repay Loan\n5. Fuel History";
    }

    public USSDResponse registerUser(USSDRequest request) {
        String[] inputParts = request.getText().split("\\*");

        if (inputParts.length < 4) {
            return USSDResponse.continueSession(
                    "Please provide your details:\n" +
                            "1. National ID\n" +
                            "2. First Name\n" +
                            "3. Last Name\n" +
                            "4. Email (optional)\n\n" +
                            "Format: 1*ID*FirstName*LastName*Email",
                    request.getSessionId(),
                    "REGISTRATION"
            );
        }

        try {
            // Extract user details
            String nationalId = inputParts[1];
            String firstName = inputParts[2];
            String lastName = inputParts[3];
            String email = inputParts.length > 4 ? inputParts[4] : "";

            // Check if user already exists
            if (userRepository.existsByPhoneNumber(request.getPhoneNumber())) {
                return USSDResponse.endSession(
                        "You are already registered. Please use other services.",
                        request.getSessionId()
                );
            }

            // Create user registration request
            // Note: This is a simplified implementation
            // In a real scenario, you'd collect more details and use proper DTOs

            return USSDResponse.endSession(
                    "Registration initiated successfully. " +
                            "You will receive an SMS with next steps. " +
                            "Thank you for choosing our service.",
                    request.getSessionId()
            );

        } catch (Exception e) {
            log.error("Error during USSD registration: {}", e.getMessage());
            return USSDResponse.endSession(
                    "Registration failed. Please try again later.",
                    request.getSessionId()
            );
        }
    }

    public USSDResponse checkBalance(USSDRequest request) {
        Optional<User> userOpt = userRepository.findByPhoneNumber(request.getPhoneNumber());
        if (userOpt.isEmpty()) {
            return USSDResponse.endSession(
                    "You are not registered. Please register first.",
                    request.getSessionId()
            );
        }

        User user = userOpt.get();

        try {
            Wallet wallet = walletRepository.findByUser(user)
                    .orElseThrow(() -> new RuntimeException("Wallet not found"));
            CreditLedger creditLedger = creditLedgerRepository.findByUser(user)
                    .orElseThrow(() -> new RuntimeException("Credit ledger not found"));

            String response = String.format(
                    "Your Account Balance:\n" +
                            "Wallet Balance: KES %,.2f\n" +
                            "Available Credit: KES %,.2f\n" +
                            "Current Debt: KES %,.2f\n" +
                            "Credit Limit: KES %,.2f\n\n" +
                            "0. Back\n00. Main Menu",
                    wallet.getAvailableBalance(),
                    creditLedger.getAvailableCredit(),
                    creditLedger.getCurrentDebt(),
                    creditLedger.getCreditLimit()
            );

            auditLogService.logAction("USSD_BALANCE_CHECK",
                    "Balance checked via USSD",
                    user.getPhoneNumber(), null, "USSD", user.getId(), true);

            return USSDResponse.continueSession(response, request.getSessionId(), "BALANCE");

        } catch (Exception e) {
            log.error("Error checking balance via USSD: {}", e.getMessage());
            return USSDResponse.endSession(
                    "Unable to retrieve balance. Please try again later.",
                    request.getSessionId()
            );
        }
    }

    public USSDResponse repayLoan(USSDRequest request) {
        Optional<User> userOpt = userRepository.findByPhoneNumber(request.getPhoneNumber());
        if (userOpt.isEmpty()) {
            return USSDResponse.endSession(
                    "You are not registered. Please register first.",
                    request.getSessionId()
            );
        }

        User user = userOpt.get();
        String[] inputParts = request.getText().split("\\*");

        if (inputParts.length == 1) {
            // Show repayment options
            CreditLedger creditLedger = creditLedgerRepository.findByUser(user)
                    .orElseThrow(() -> new RuntimeException("Credit ledger not found"));

            if (creditLedger.getCurrentDebt().compareTo(BigDecimal.ZERO) <= 0) {
                return USSDResponse.endSession(
                        "You have no outstanding loan to repay.",
                        request.getSessionId()
                );
            }

            String response = String.format(
                    "Loan Repayment:\n" +
                            "Current Debt: KES %,.2f\n\n" +
                            "Enter amount to repay:\n" +
                            "Format: 4*Amount\n\n" +
                            "0. Back\n00. Main Menu",
                    creditLedger.getCurrentDebt()
            );

            return USSDResponse.continueSession(response, request.getSessionId(), "REPAYMENT_AMOUNT");
        }

        if (inputParts.length == 2) {
            try {
                BigDecimal amount = new BigDecimal(inputParts[1]);
                CreditLedger creditLedger = creditLedgerRepository.findByUser(user)
                        .orElseThrow(() -> new RuntimeException("Credit ledger not found"));

                if (amount.compareTo(BigDecimal.ZERO) <= 0) {
                    return USSDResponse.continueSession(
                            "Invalid amount. Please enter a positive amount:",
                            request.getSessionId(),
                            "REPAYMENT_AMOUNT"
                    );
                }

                if (amount.compareTo(creditLedger.getCurrentDebt()) > 0) {
                    return USSDResponse.continueSession(
                            "Amount exceeds current debt. Maximum: KES " +
                                    String.format("%,.2f", creditLedger.getCurrentDebt()) +
                                    "\nEnter new amount:",
                            request.getSessionId(),
                            "REPAYMENT_AMOUNT"
                    );
                }

                // Initiate STK Push for repayment
                boolean stkInitiated = mPesaService.initiateSTKPush(
                        user.getPhoneNumber(),
                        amount,
                        "LOAN_REPAYMENT"
                );

                if (stkInitiated) {
                    String response = String.format(
                            "Payment request sent for KES %,.2f. " +
                                    "Check your phone to complete MPesa payment.",
                            amount
                    );

                    auditLogService.logAction("USSD_LOAN_REPAYMENT_INITIATED",
                            String.format("Loan repayment initiated via USSD: %s", amount),
                            user.getPhoneNumber(), null, "USSD", user.getId(), true);

                    return USSDResponse.endSession(response, request.getSessionId());
                } else {
                    return USSDResponse.endSession(
                            "Failed to initiate payment. Please try again later.",
                            request.getSessionId()
                    );
                }

            } catch (NumberFormatException e) {
                return USSDResponse.continueSession(
                        "Invalid amount format. Please enter a valid number:",
                        request.getSessionId(),
                        "REPAYMENT_AMOUNT"
                );
            } catch (Exception e) {
                log.error("Error processing loan repayment: {}", e.getMessage());
                return USSDResponse.endSession(
                        "Error processing repayment. Please try again later.",
                        request.getSessionId()
                );
            }
        }

        return showMainMenu(request);
    }

    public USSDResponse getFuelHistory(USSDRequest request) {
        Optional<User> userOpt = userRepository.findByPhoneNumber(request.getPhoneNumber());
        if (userOpt.isEmpty()) {
            return USSDResponse.endSession(
                    "You are not registered. Please register first.",
                    request.getSessionId()
            );
        }

        User user = userOpt.get();

        try {
            List<Transaction> recentTransactions = transactionRepository.findByUser(user)
                    .stream()
                    .filter(t -> t.getType().toString().contains("FUEL"))
                    .limit(5)
                    .toList();

            if (recentTransactions.isEmpty()) {
                return USSDResponse.endSession(
                        "No fuel transactions found.",
                        request.getSessionId()
                );
            }

            StringBuilder response = new StringBuilder();
            response.append("Last 5 Fuel Transactions:\n\n");

            for (Transaction transaction : recentTransactions) {
                response.append(String.format(
                        "KES %,.2f - %s\n%s\n\n",
                        transaction.getAmount(),
                        transaction.getCreatedAt().toLocalDate(),
                        transaction.getLocation() != null ? transaction.getLocation() : ""
                ));
            }

            response.append("0. Back\n00. Main Menu");

            auditLogService.logAction("USSD_FUEL_HISTORY",
                    "Fuel history checked via USSD",
                    user.getPhoneNumber(), null, "USSD", user.getId(), true);

            return USSDResponse.continueSession(response.toString(), request.getSessionId(), "HISTORY");

        } catch (Exception e) {
            log.error("Error retrieving fuel history: {}", e.getMessage());
            return USSDResponse.endSession(
                    "Unable to retrieve transaction history. Please try again later.",
                    request.getSessionId()
            );
        }
    }

    public USSDResponse applyForCard(USSDRequest request) {
        Optional<User> userOpt = userRepository.findByPhoneNumber(request.getPhoneNumber());
        if (userOpt.isEmpty()) {
            return USSDResponse.endSession(
                    "You are not registered. Please register first.",
                    request.getSessionId()
            );
        }

        User user = userOpt.get();

        // Check if user has approved KYC
        if (user.getKycStatus() != com.bankingsystem.model.enums.KYCStatus.APPROVED) {
            return USSDResponse.endSession(
                    "KYC not approved. Please complete KYC verification first.",
                    request.getSessionId()
            );
        }

        String response =
                "Card Application:\n\n" +
                        "1. Prepaid Card\n" +
                        "2. Credit Card\n\n" +
                        "Select card type:\n\n" +
                        "0. Back\n00. Main Menu";

        return USSDResponse.continueSession(response, request.getSessionId(), "CARD_TYPE");
    }

    private USSDResponse showMainMenu(USSDRequest request) {
        String menu =
                "Welcome to FuelPay Banking\n\n" +
                        "1. Register\n" +
                        "2. Apply for Card\n" +
                        "3. Check Balance\n" +
                        "4. Repay Loan\n" +
                        "5. Fuel History\n\n" +
                        "Select option:";

        return USSDResponse.continueSession(menu, request.getSessionId(), "MAIN_MENU");
    }

    private USSDResponse handleRegistration(USSDRequest request, String[] inputParts) {
        return registerUser(request);
    }

    private USSDResponse handleCardApplication(USSDRequest request, String[] inputParts) {
        return applyForCard(request);
    }

    private USSDResponse handleBalanceCheck(USSDRequest request, String[] inputParts) {
        return checkBalance(request);
    }

    private USSDResponse handleLoanRepayment(USSDRequest request, String[] inputParts) {
        return repayLoan(request);
    }

    private USSDResponse handleFuelHistory(USSDRequest request, String[] inputParts) {
        return getFuelHistory(request);
    }
}