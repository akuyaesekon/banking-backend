package com.bankingsystem.service;

import com.bankingsystem.dto.response.WalletResponse;
import com.bankingsystem.exception.InsufficientBalanceException;
import com.bankingsystem.exception.ResourceNotFoundException;
import com.bankingsystem.model.Wallet;
import com.bankingsystem.model.User;
import com.bankingsystem.model.Transaction;
import com.bankingsystem.model.CreditLedger;
import com.bankingsystem.model.enums.TransactionType;
import com.bankingsystem.model.enums.TransactionStatus;
import com.bankingsystem.repository.WalletRepository;
import com.bankingsystem.repository.UserRepository;
import com.bankingsystem.repository.TransactionRepository;
import com.bankingsystem.repository.CreditLedgerRepository;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class WalletService {

    private final WalletRepository walletRepository;
    private final UserRepository userRepository;
    private final TransactionRepository transactionRepository;
    private final CreditLedgerRepository creditLedgerRepository;
    private final AuditLogService auditLogService;

    // REMOVED: MPesaService dependency to break circular reference

    public WalletResponse getUserWallet(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));

        Wallet wallet = walletRepository.findByUser(user)
                .orElseThrow(() -> new ResourceNotFoundException("Wallet", "user id", userId));

        return mapToWalletResponse(wallet);
    }

    public BigDecimal getWalletBalance(Long walletId) {
        Wallet wallet = walletRepository.findById(walletId)
                .orElseThrow(() -> new ResourceNotFoundException("Wallet", "id", walletId));
        return wallet.getAvailableBalance();
    }

    public BigDecimal getWalletBalanceByUserId(Long userId) {
        Wallet wallet = walletRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Wallet", "user id", userId));
        return wallet.getAvailableBalance();
    }

    @Transactional
    public void topUpWallet(Long walletId, BigDecimal amount) {
        Wallet wallet = walletRepository.findById(walletId)
                .orElseThrow(() -> new ResourceNotFoundException("Wallet", "id", walletId));

        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Amount must be greater than zero");
        }

        // Calculate fee (10% for top-up)
        BigDecimal fee = amount.multiply(BigDecimal.valueOf(0.10));
        BigDecimal netAmount = amount.subtract(fee);

        // Update wallet balance
        BigDecimal balanceBefore = wallet.getBalance();
        wallet.addBalance(netAmount);
        walletRepository.save(wallet);

        // Record transaction
        Transaction transaction = createTransaction(
                wallet.getUser(),
                TransactionType.WALLET_TOPUP,
                amount,
                fee,
                netAmount,
                balanceBefore,
                wallet.getBalance(),
                "Wallet top-up"
        );
        transactionRepository.save(transaction);

        auditLogService.logAction("WALLET_TOPUP",
                String.format("Wallet topped up: %s, Amount: %s, Fee: %s, Net: %s",
                        wallet.getUser().getPhoneNumber(), amount, fee, netAmount),
                wallet.getUser().getPhoneNumber(), null, "WALLET", wallet.getId(), true);

        log.info("Wallet {} topped up with amount: {}, fee: {}, net: {}",
                walletId, amount, fee, netAmount);
    }

    @Transactional
    public void topUpWalletByUserId(Long userId, BigDecimal amount) {
        Wallet wallet = walletRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Wallet", "user id", userId));
        topUpWallet(wallet.getId(), amount);
    }

    @Transactional
    public void processMPesaTopUp(Long userId, BigDecimal amount, String mpesaTransactionId) {
        Wallet wallet = walletRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Wallet", "user id", userId));

        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Amount must be greater than zero");
        }

        // Calculate fee (10% for MPesa top-up)
        BigDecimal fee = amount.multiply(BigDecimal.valueOf(0.10));
        BigDecimal netAmount = amount.subtract(fee);

        // Update wallet balance
        BigDecimal balanceBefore = wallet.getBalance();
        wallet.addBalance(netAmount);
        walletRepository.save(wallet);

        // Record transaction
        Transaction transaction = createTransaction(
                wallet.getUser(),
                TransactionType.WALLET_TOPUP,
                amount,
                fee,
                netAmount,
                balanceBefore,
                wallet.getBalance(),
                "Wallet top-up via MPesa - Ref: " + mpesaTransactionId
        );
        transactionRepository.save(transaction);

        auditLogService.logAction("MPESA_WALLET_TOPUP",
                String.format("MPesa wallet top-up: %s, Amount: %s, Fee: %s, Net: %s, MPesaRef: %s",
                        wallet.getUser().getPhoneNumber(), amount, fee, netAmount, mpesaTransactionId),
                wallet.getUser().getPhoneNumber(), null, "WALLET", wallet.getId(), true);

        log.info("MPesa top-up processed for user {}: amount: {}, fee: {}, net: {}, ref: {}",
                userId, amount, fee, netAmount, mpesaTransactionId);
    }

    @Transactional
    public void deductFromWallet(Long userId, BigDecimal amount, String description) {
        Wallet wallet = walletRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Wallet", "user id", userId));

        if (!wallet.hasSufficientBalance(amount)) {
            throw new InsufficientBalanceException(
                    wallet.getAvailableBalance(),
                    amount,
                    "Insufficient wallet balance for deduction"
            );
        }

        BigDecimal balanceBefore = wallet.getBalance();
        wallet.deductBalance(amount);
        walletRepository.save(wallet);

        // Record transaction
        Transaction transaction = createTransaction(
                wallet.getUser(),
                TransactionType.WALLET_DEDUCTION,
                amount,
                BigDecimal.ZERO,
                amount,
                balanceBefore,
                wallet.getBalance(),
                description
        );
        transactionRepository.save(transaction);

        auditLogService.logAction("WALLET_DEDUCTION",
                String.format("Wallet deduction: %s, Amount: %s, Description: %s",
                        wallet.getUser().getPhoneNumber(), amount, description),
                wallet.getUser().getPhoneNumber(), null, "WALLET", wallet.getId(), true);
    }

    @Transactional
    public void lockWalletAmount(Long userId, BigDecimal amount) {
        Wallet wallet = walletRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Wallet", "user id", userId));

        if (!wallet.hasSufficientBalance(amount)) {
            throw new InsufficientBalanceException(
                    wallet.getAvailableBalance(),
                    amount,
                    "Insufficient available balance to lock amount"
            );
        }

        int result = walletRepository.lockAmount(userId, amount);
        if (result == 0) {
            throw new RuntimeException("Failed to lock amount in wallet");
        }

        auditLogService.logAction("WALLET_AMOUNT_LOCKED",
                String.format("Amount locked: %s, Amount: %s",
                        wallet.getUser().getPhoneNumber(), amount),
                wallet.getUser().getPhoneNumber(), null, "WALLET", wallet.getId(), true);

        log.info("Amount {} locked in wallet for user {}", amount, userId);
    }

    @Transactional
    public void unlockWalletAmount(Long userId, BigDecimal amount) {
        Wallet wallet = walletRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Wallet", "user id", userId));

        int result = walletRepository.unlockAmount(userId, amount);
        if (result == 0) {
            throw new RuntimeException("Failed to unlock amount from wallet");
        }

        auditLogService.logAction("WALLET_AMOUNT_UNLOCKED",
                String.format("Amount unlocked: %s, Amount: %s",
                        wallet.getUser().getPhoneNumber(), amount),
                wallet.getUser().getPhoneNumber(), null, "WALLET", wallet.getId(), true);

        log.info("Amount {} unlocked from wallet for user {}", amount, userId);
    }

    @Transactional
    public void transferBetweenWallets(Long fromUserId, Long toUserId, BigDecimal amount, String description) {
        if (fromUserId.equals(toUserId)) {
            throw new IllegalArgumentException("Cannot transfer to the same wallet");
        }

        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Transfer amount must be greater than zero");
        }

        Wallet fromWallet = walletRepository.findByUserId(fromUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Wallet", "user id", fromUserId));

        Wallet toWallet = walletRepository.findByUserId(toUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Wallet", "user id", toUserId));

        if (!fromWallet.hasSufficientBalance(amount)) {
            throw new InsufficientBalanceException(
                    fromWallet.getAvailableBalance(),
                    amount,
                    "Insufficient balance for transfer"
            );
        }

        // Calculate transfer fee (1%)
        BigDecimal fee = amount.multiply(BigDecimal.valueOf(0.01));
        BigDecimal netAmount = amount.subtract(fee);

        // Perform transfer
        BigDecimal fromBalanceBefore = fromWallet.getBalance();
        fromWallet.deductBalance(amount);
        walletRepository.save(fromWallet);

        BigDecimal toBalanceBefore = toWallet.getBalance();
        toWallet.addBalance(netAmount);
        walletRepository.save(toWallet);

        // Record transactions
        Transaction debitTransaction = createTransaction(
                fromWallet.getUser(),
                TransactionType.WALLET_TRANSFER_OUT,
                amount,
                fee,
                amount.negate(),
                fromBalanceBefore,
                fromWallet.getBalance(),
                String.format("Transfer to %s: %s", toWallet.getUser().getPhoneNumber(), description)
        );
        transactionRepository.save(debitTransaction);

        Transaction creditTransaction = createTransaction(
                toWallet.getUser(),
                TransactionType.WALLET_TRANSFER_IN,
                netAmount,
                BigDecimal.ZERO,
                netAmount,
                toBalanceBefore,
                toWallet.getBalance(),
                String.format("Transfer from %s: %s", fromWallet.getUser().getPhoneNumber(), description)
        );
        transactionRepository.save(creditTransaction);

        auditLogService.logAction("WALLET_TRANSFER",
                String.format("Transfer: %s -> %s, Amount: %s, Fee: %s, Net: %s",
                        fromWallet.getUser().getPhoneNumber(),
                        toWallet.getUser().getPhoneNumber(),
                        amount, fee, netAmount),
                fromWallet.getUser().getPhoneNumber(), null, "WALLET", fromWallet.getId(), true);
    }

    public List<TransactionSummary> getWalletTransactions(Long walletId, int limit) {
        Wallet wallet = walletRepository.findById(walletId)
                .orElseThrow(() -> new ResourceNotFoundException("Wallet", "id", walletId));

        List<Transaction> transactions = transactionRepository.findByUserIdOrderByCreatedAtDesc(
                        wallet.getUser().getId()).stream()
                .limit(limit)
                .collect(Collectors.toList());

        return transactions.stream()
                .map(this::mapToTransactionSummary)
                .collect(Collectors.toList());
    }

    public List<TransactionSummary> getWalletTransactionsByUserId(Long userId, int limit) {
        Wallet wallet = walletRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Wallet", "user id", userId));
        return getWalletTransactions(wallet.getId(), limit);
    }

    public CreditInfoResponse getCreditInformation(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));

        Wallet wallet = walletRepository.findByUser(user)
                .orElseThrow(() -> new ResourceNotFoundException("Wallet", "user id", userId));

        CreditLedger creditLedger = creditLedgerRepository.findByUser(user)
                .orElseThrow(() -> new ResourceNotFoundException("Credit ledger", "user id", userId));

        CreditInfoResponse creditInfo = new CreditInfoResponse();
        creditInfo.setCurrentDebt(creditLedger.getCurrentDebt());
        creditInfo.setCreditLimit(creditLedger.getCreditLimit());
        creditInfo.setAvailableCredit(creditLedger.getAvailableCredit());
        creditInfo.setSuspended(creditLedger.isSuspended());
        creditInfo.setInterestRate(creditLedger.getInterestRate());
        creditInfo.setWalletBalance(wallet.getAvailableBalance());
        creditInfo.setTotalAvailable(creditInfo.getAvailableCredit().add(wallet.getAvailableBalance()));

        return creditInfo;
    }

    @Transactional
    public void useCreditForPayment(Long userId, BigDecimal amount, String description) {
        CreditLedger creditLedger = creditLedgerRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Credit ledger", "user id", userId));

        if (creditLedger.isSuspended()) {
            throw new RuntimeException("Credit account is suspended");
        }

        if (creditLedger.getAvailableCredit().compareTo(amount) < 0) {
            throw new InsufficientBalanceException(
                    creditLedger.getAvailableCredit(),
                    amount,
                    "Insufficient credit limit"
            );
        }

        int result = creditLedgerRepository.addToDebt(userId, amount);
        if (result == 0) {
            throw new RuntimeException("Failed to use credit for payment");
        }

        // Record credit transaction
        Transaction transaction = createTransaction(
                creditLedger.getUser(),
                TransactionType.CREDIT_USAGE,
                amount,
                BigDecimal.ZERO,
                amount,
                creditLedger.getCurrentDebt().subtract(amount),
                creditLedger.getCurrentDebt(),
                description
        );
        transactionRepository.save(transaction);

        auditLogService.logAction("CREDIT_USAGE",
                String.format("Credit used: %s, Amount: %s, Description: %s",
                        creditLedger.getUser().getPhoneNumber(), amount, description),
                creditLedger.getUser().getPhoneNumber(), null, "CREDIT", creditLedger.getId(), true);
    }

    @Transactional
    public void repayCredit(Long userId, BigDecimal amount) {
        CreditLedger creditLedger = creditLedgerRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Credit ledger", "user id", userId));

        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Repayment amount must be greater than zero");
        }

        if (amount.compareTo(creditLedger.getCurrentDebt()) > 0) {
            throw new IllegalArgumentException("Repayment amount cannot exceed current debt");
        }

        // First check if user has sufficient wallet balance
        Wallet wallet = walletRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Wallet", "user id", userId));

        if (!wallet.hasSufficientBalance(amount)) {
            throw new InsufficientBalanceException(
                    wallet.getAvailableBalance(),
                    amount,
                    "Insufficient wallet balance for credit repayment"
            );
        }

        // Deduct from wallet
        wallet.deductBalance(amount);
        walletRepository.save(wallet);

        // Reduce credit debt
        int result = creditLedgerRepository.reduceDebt(userId, amount);
        if (result == 0) {
            throw new RuntimeException("Failed to process credit repayment");
        }

        // Record wallet transaction
        Transaction walletTransaction = createTransaction(
                wallet.getUser(),
                TransactionType.CREDIT_REPAYMENT,
                amount,
                BigDecimal.ZERO,
                amount.negate(),
                wallet.getBalance().add(amount),
                wallet.getBalance(),
                "Credit repayment"
        );
        transactionRepository.save(walletTransaction);

        auditLogService.logAction("CREDIT_REPAYMENT",
                String.format("Credit repayment: %s, Amount: %s",
                        wallet.getUser().getPhoneNumber(), amount),
                wallet.getUser().getPhoneNumber(), null, "CREDIT", creditLedger.getId(), true);
    }

    private WalletResponse mapToWalletResponse(Wallet wallet) {
        WalletResponse response = new WalletResponse();
        response.setId(wallet.getId());
        response.setUserId(wallet.getUser().getId());
        response.setBalance(wallet.getBalance());
        response.setAvailableBalance(wallet.getAvailableBalance());
        response.setLockedAmount(wallet.getLockedAmount());
        response.setCreatedAt(wallet.getCreatedAt());
        response.setUpdatedAt(wallet.getUpdatedAt());
        return response;
    }

    private TransactionSummary mapToTransactionSummary(Transaction transaction) {
        TransactionSummary summary = new TransactionSummary();
        summary.setId(transaction.getId());
        summary.setType(transaction.getType());
        summary.setAmount(transaction.getAmount());
        summary.setFee(transaction.getFee());
        summary.setNetAmount(transaction.getNetAmount());
        summary.setDescription(transaction.getDescription());
        summary.setStatus(transaction.getStatus());
        summary.setCreatedAt(transaction.getCreatedAt());
        return summary;
    }

    private Transaction createTransaction(User user, TransactionType type, BigDecimal amount,
                                          BigDecimal fee, BigDecimal netAmount,
                                          BigDecimal balanceBefore, BigDecimal balanceAfter,
                                          String description) {
        Transaction transaction = new Transaction();
        transaction.setUser(user);
        transaction.setType(type);
        transaction.setAmount(amount);
        transaction.setFee(fee);
        transaction.setNetAmount(netAmount);
        transaction.setBalanceBefore(balanceBefore);
        transaction.setBalanceAfter(balanceAfter);
        transaction.setDescription(description);
        transaction.setStatus(TransactionStatus.COMPLETED);
        transaction.setCreatedAt(LocalDateTime.now());
        return transaction;
    }

    // Inner classes for response objects
    @Data
    public static class CreditInfoResponse {
        private BigDecimal currentDebt;
        private BigDecimal creditLimit;
        private BigDecimal availableCredit;
        private boolean suspended;
        private BigDecimal interestRate;
        private BigDecimal walletBalance;
        private BigDecimal totalAvailable;
    }

    @Data
    public static class TransactionSummary {
        private Long id;
        private TransactionType type;
        private BigDecimal amount;
        private BigDecimal fee;
        private BigDecimal netAmount;
        private String description;
        private TransactionStatus status;
        private LocalDateTime createdAt;
    }
}