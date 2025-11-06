package com.bankingsystem.service;

import com.bankingsystem.dto.request.TransactionRequest;
import com.bankingsystem.dto.response.TransactionResponse;
import com.bankingsystem.model.Transaction;
import com.bankingsystem.model.User;
import com.bankingsystem.model.Card;
import com.bankingsystem.model.Wallet;
import com.bankingsystem.model.CreditLedger;
import com.bankingsystem.model.enums.TransactionStatus;
import com.bankingsystem.model.enums.TransactionType;
import com.bankingsystem.model.enums.CardType;
import com.bankingsystem.repository.TransactionRepository;
import com.bankingsystem.repository.UserRepository;
import com.bankingsystem.repository.CardRepository;
import com.bankingsystem.repository.WalletRepository;
import com.bankingsystem.repository.CreditLedgerRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class TransactionService {

    private final TransactionRepository transactionRepository;
    private final UserRepository userRepository;
    private final CardRepository cardRepository;
    private final WalletRepository walletRepository;
    private final CreditLedgerRepository creditLedgerRepository;
    private final CardAuthorizationService cardAuthorizationService;
    private final BankIntegrationService bankIntegrationService;
    private final AuditLogService auditLogService;

    @Transactional
    public TransactionResponse processFuelTransaction(TransactionRequest request) {
        log.info("Processing fuel transaction for card: {}", request.getCardNumber());

        // Use CardAuthorizationService for validation
        Card card = cardAuthorizationService.validateCardForTransaction(request.getCardNumber());
        User user = card.getUser();

        // Process transaction based on card type
        Transaction transaction;
        if (card.getCardType() == CardType.PREPAID) {
            transaction = processPrepaidFuelTransaction(user, card, request);
        } else {
            transaction = processCreditFuelTransaction(user, card, request);
        }

        // Notify bank about the transaction
        bankIntegrationService.notifyTransaction(
                card.getCardReference(),
                request.getAmount().toString(),
                transaction.getTransactionId()
        );

        return mapToTransactionResponse(transaction);
    }

    @Transactional
    public TransactionResponse processRepayment(TransactionRequest request) {
        User user = userRepository.findById(
                cardRepository.findByCardNumber(request.getCardNumber())
                        .orElseThrow(() -> new RuntimeException("Card not found"))
                        .getUser().getId()
        ).orElseThrow(() -> new RuntimeException("User not found"));

        CreditLedger creditLedger = creditLedgerRepository.findByUser(user)
                .orElseThrow(() -> new RuntimeException("Credit ledger not found"));

        if (creditLedger.getCurrentDebt().compareTo(BigDecimal.ZERO) <= 0) {
            throw new RuntimeException("No outstanding debt to repay");
        }

        if (request.getAmount().compareTo(creditLedger.getCurrentDebt()) > 0) {
            throw new RuntimeException("Repayment amount exceeds current debt");
        }

        // Process repayment
        creditLedger.reduceDebt(request.getAmount());
        creditLedgerRepository.save(creditLedger);

        // Check if debt is fully paid and lift suspension if applicable
        if (creditLedger.getCurrentDebt().compareTo(BigDecimal.ZERO) == 0 && creditLedger.isSuspended()) {
            creditLedger.setSuspended(false);
            creditLedger.setSuspensionLiftedAt(LocalDateTime.now());
            creditLedgerRepository.save(creditLedger);
        }

        // Create transaction record
        Transaction transaction = new Transaction();
        transaction.setUser(user);
        transaction.setCardNumber(request.getCardNumber());
        transaction.setType(TransactionType.LOAN_REPAYMENT);
        transaction.setAmount(request.getAmount());
        transaction.setFee(BigDecimal.ZERO);
        transaction.setNetAmount(request.getAmount());
        transaction.setBalanceBefore(creditLedger.getCurrentDebt().add(request.getAmount()));
        transaction.setBalanceAfter(creditLedger.getCurrentDebt());
        transaction.setDescription("Loan repayment");
        transaction.setStatus(TransactionStatus.COMPLETED);
        transaction.setReference(request.getTransactionReference());
        transaction.setCompletedAt(LocalDateTime.now());

        Transaction savedTransaction = transactionRepository.save(transaction);

        auditLogService.logAction("LOAN_REPAYMENT",
                String.format("Loan repayment: %s, Amount: %s",
                        user.getPhoneNumber(), request.getAmount()),
                user.getPhoneNumber(), null, "TRANSACTION", savedTransaction.getId(), true);

        return mapToTransactionResponse(savedTransaction);
    }

    // FIXED: Use the correct repository method
    public List<TransactionResponse> getUserTransactions(Long userId, int limit) {
        // Validate user exists
        if (!userRepository.existsById(userId)) {
            throw new RuntimeException("User not found");
        }

        // Use the repository method that orders by createdAt descending
        List<Transaction> transactions = transactionRepository.findByUserIdOrderByCreatedAtDesc(userId);

        // Apply limit manually since we're using List instead of Page
        return transactions.stream()
                .limit(limit)
                .map(this::mapToTransactionResponse)
                .collect(Collectors.toList());
    }

    // FIXED: Use the correct repository method
    public TransactionResponse getTransactionById(Long transactionId) {
        Transaction transaction = transactionRepository.findById(transactionId)
                .orElseThrow(() -> new RuntimeException("Transaction not found"));
        return mapToTransactionResponse(transaction);
    }

    // FIXED: Use the correct repository method with ordering
    public List<TransactionResponse> getCardTransactions(String cardNumber, int limit) {
        // Get transactions and order by createdAt descending, then apply limit
        List<Transaction> transactions = transactionRepository.findByCardNumber(cardNumber);

        // Sort by createdAt descending and apply limit
        return transactions.stream()
                .sorted((t1, t2) -> t2.getCreatedAt().compareTo(t1.getCreatedAt()))
                .limit(limit)
                .map(this::mapToTransactionResponse)
                .collect(Collectors.toList());
    }

    @Transactional
    public void reverseTransaction(Long transactionId) {
        Transaction originalTransaction = transactionRepository.findById(transactionId)
                .orElseThrow(() -> new RuntimeException("Transaction not found"));

        if (originalTransaction.getStatus() != TransactionStatus.COMPLETED) {
            throw new RuntimeException("Only completed transactions can be reversed");
        }

        // Create reversal transaction
        Transaction reversalTransaction = new Transaction();
        reversalTransaction.setUser(originalTransaction.getUser());
        reversalTransaction.setCardNumber(originalTransaction.getCardNumber());
        reversalTransaction.setType(TransactionType.REVERSAL);
        reversalTransaction.setAmount(originalTransaction.getAmount());
        reversalTransaction.setFee(BigDecimal.ZERO);
        reversalTransaction.setNetAmount(originalTransaction.getAmount().negate());
        reversalTransaction.setDescription("Reversal of transaction: " + originalTransaction.getTransactionId());
        reversalTransaction.setStatus(TransactionStatus.COMPLETED);
        reversalTransaction.setReference("REV-" + originalTransaction.getReference());
        reversalTransaction.setReversalOf(originalTransaction);
        reversalTransaction.setCompletedAt(LocalDateTime.now());

        transactionRepository.save(reversalTransaction);

        // Reverse the financial impact based on transaction type
        reverseFinancialImpact(originalTransaction);

        // Update original transaction status
        originalTransaction.setStatus(TransactionStatus.REVERSED);
        transactionRepository.save(originalTransaction);

        auditLogService.logAction("TRANSACTION_REVERSAL",
                String.format("Transaction reversed: %s", originalTransaction.getTransactionId()),
                originalTransaction.getUser().getPhoneNumber(), null, "TRANSACTION", originalTransaction.getId(), true);
    }

    // Additional useful methods you might want to add:

    public List<TransactionResponse> getUserRecentTransactions(Long userId, int days) {
        LocalDateTime since = LocalDateTime.now().minusDays(days);
        List<Transaction> transactions = transactionRepository.findRecentTransactionsByUserId(userId, since);
        return transactions.stream()
                .map(this::mapToTransactionResponse)
                .collect(Collectors.toList());
    }

    public List<TransactionResponse> getUserTransactionsByType(Long userId, List<TransactionType> types, int limit) {
        List<Transaction> transactions = transactionRepository.findByUserIdAndTypeInOrderByCreatedAtDesc(userId, types);
        return transactions.stream()
                .limit(limit)
                .map(this::mapToTransactionResponse)
                .collect(Collectors.toList());
    }

    public List<TransactionResponse> getTransactionsByStatus(TransactionStatus status, int limit) {
        List<Transaction> transactions = transactionRepository.findByStatus(status);
        return transactions.stream()
                .limit(limit)
                .map(this::mapToTransactionResponse)
                .collect(Collectors.toList());
    }

    public List<TransactionResponse> getTransactionsInDateRange(LocalDateTime start, LocalDateTime end, int limit) {
        List<Transaction> transactions = transactionRepository.findByCreatedAtBetween(start, end);
        return transactions.stream()
                .sorted((t1, t2) -> t2.getCreatedAt().compareTo(t1.getCreatedAt()))
                .limit(limit)
                .map(this::mapToTransactionResponse)
                .collect(Collectors.toList());
    }

    private Transaction processPrepaidFuelTransaction(User user, Card card, TransactionRequest request) {
        Wallet wallet = walletRepository.findByUser(user)
                .orElseThrow(() -> new RuntimeException("Wallet not found"));

        if (!wallet.hasSufficientBalance(request.getAmount())) {
            throw new RuntimeException("Insufficient wallet balance");
        }

        // Deduct from wallet
        wallet.deductBalance(request.getAmount());
        walletRepository.save(wallet);

        // Create transaction record
        Transaction transaction = createTransaction(user, card, request, TransactionType.FUEL_PURCHASE);
        transaction.setBalanceBefore(wallet.getBalance().add(request.getAmount()));
        transaction.setBalanceAfter(wallet.getBalance());
        transaction.setStatus(TransactionStatus.COMPLETED);
        transaction.setCompletedAt(LocalDateTime.now());

        return transactionRepository.save(transaction);
    }

    private Transaction processCreditFuelTransaction(User user, Card card, TransactionRequest request) {
        CreditLedger creditLedger = creditLedgerRepository.findByUser(user)
                .orElseThrow(() -> new RuntimeException("Credit ledger not found"));

        if (creditLedger.isSuspended()) {
            throw new RuntimeException("Credit account is suspended");
        }

        // Apply 10% markup for credit transactions
        BigDecimal markedUpAmount = request.getAmount().multiply(BigDecimal.valueOf(1.10));

        if (!creditLedger.canBorrow(markedUpAmount)) {
            throw new RuntimeException("Insufficient credit limit");
        }

        // Add to debt
        creditLedger.addDebt(markedUpAmount);
        creditLedgerRepository.save(creditLedger);

        // Create transaction record
        Transaction transaction = createTransaction(user, card, request, TransactionType.FUEL_PURCHASE);
        transaction.setAmount(markedUpAmount);
        transaction.setFee(markedUpAmount.subtract(request.getAmount()));
        transaction.setNetAmount(markedUpAmount);
        transaction.setBalanceBefore(creditLedger.getCurrentDebt().subtract(markedUpAmount));
        transaction.setBalanceAfter(creditLedger.getCurrentDebt());
        transaction.setDescription("Fuel purchase on credit with 10% markup");
        transaction.setStatus(TransactionStatus.COMPLETED);
        transaction.setCompletedAt(LocalDateTime.now());

        return transactionRepository.save(transaction);
    }

    private Transaction createTransaction(User user, Card card, TransactionRequest request, TransactionType type) {
        Transaction transaction = new Transaction();
        transaction.setUser(user);
        transaction.setCardNumber(card.getCardNumber());
        transaction.setType(type);
        transaction.setAmount(request.getAmount());
        transaction.setDescription("Fuel purchase at " + request.getLocation());
        transaction.setReference(request.getTransactionReference());
        transaction.setMerchantId(request.getMerchantId());
        transaction.setTerminalId(request.getTerminalId());
        transaction.setLocation(request.getLocation());
        transaction.setFuelType(request.getFuelType());
        transaction.setVehicleRegistration(request.getVehicleRegistration());
        return transaction;
    }

    private void reverseFinancialImpact(Transaction transaction) {
        // Implementation depends on transaction type
        // This would reverse the wallet deduction or credit debt addition
        try {
            User user = transaction.getUser();

            if (transaction.getType() == TransactionType.FUEL_PURCHASE) {
                Card card = cardRepository.findByCardNumber(transaction.getCardNumber())
                        .orElseThrow(() -> new RuntimeException("Card not found"));

                if (card.getCardType() == CardType.PREPAID) {
                    // Reverse wallet deduction
                    Wallet wallet = walletRepository.findByUser(user)
                            .orElseThrow(() -> new RuntimeException("Wallet not found"));
                    wallet.addBalance(transaction.getAmount());
                    walletRepository.save(wallet);
                } else {
                    // Reverse credit debt
                    CreditLedger creditLedger = creditLedgerRepository.findByUser(user)
                            .orElseThrow(() -> new RuntimeException("Credit ledger not found"));
                    creditLedger.reduceDebt(transaction.getAmount());
                    creditLedgerRepository.save(creditLedger);
                }
            } else if (transaction.getType() == TransactionType.LOAN_REPAYMENT) {
                // Reverse repayment (add back to debt)
                CreditLedger creditLedger = creditLedgerRepository.findByUser(user)
                        .orElseThrow(() -> new RuntimeException("Credit ledger not found"));
                creditLedger.addDebt(transaction.getAmount());
                creditLedgerRepository.save(creditLedger);
            }

        } catch (Exception e) {
            log.error("Error reversing financial impact for transaction {}: {}",
                    transaction.getTransactionId(), e.getMessage());
            throw new RuntimeException("Failed to reverse transaction financial impact");
        }
    }

    private TransactionResponse mapToTransactionResponse(Transaction transaction) {
        TransactionResponse response = new TransactionResponse();
        response.setId(transaction.getId());
        response.setTransactionId(transaction.getTransactionId());
        response.setUserId(transaction.getUser().getId());
        response.setCardNumber(transaction.getCardNumber());
        response.setType(transaction.getType());
        response.setAmount(transaction.getAmount());
        response.setFee(transaction.getFee());
        response.setNetAmount(transaction.getNetAmount());
        response.setBalanceBefore(transaction.getBalanceBefore());
        response.setBalanceAfter(transaction.getBalanceAfter());
        response.setStatus(transaction.getStatus());
        response.setDescription(transaction.getDescription());
        response.setReference(transaction.getReference());
        response.setMerchantId(transaction.getMerchantId());
        response.setTerminalId(transaction.getTerminalId());
        response.setLocation(transaction.getLocation());
        response.setFuelType(transaction.getFuelType());
        response.setAuthorizationCode(transaction.getAuthorizationCode());
        response.setCreatedAt(transaction.getCreatedAt());
        return response;
    }
}