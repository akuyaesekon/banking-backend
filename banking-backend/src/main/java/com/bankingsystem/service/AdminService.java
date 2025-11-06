package com.bankingsystem.service;

import com.bankingsystem.model.User;
import com.bankingsystem.model.Card;
import com.bankingsystem.model.Transaction;
import com.bankingsystem.model.KYCDocument;
import com.bankingsystem.model.CreditLedger;
import com.bankingsystem.model.Wallet;
import com.bankingsystem.model.enums.KYCStatus;
import com.bankingsystem.model.enums.TransactionStatus;
import com.bankingsystem.model.enums.TransactionType;
import com.bankingsystem.repository.UserRepository;
import com.bankingsystem.repository.CardRepository;
import com.bankingsystem.repository.TransactionRepository;
import com.bankingsystem.repository.KYCDocumentRepository;
import com.bankingsystem.repository.CreditLedgerRepository;
import com.bankingsystem.repository.WalletRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class AdminService {

    private final UserRepository userRepository;
    private final CardRepository cardRepository;
    private final TransactionRepository transactionRepository;
    private final KYCDocumentRepository kycDocumentRepository;
    private final CreditLedgerRepository creditLedgerRepository;
    private final WalletRepository walletRepository;
    private final AuditLogService auditLogService;

    public List<User> getAllUsers() {
        return userRepository.findAll();
    }

    public List<User> getPendingKYCUsers() {
        return userRepository.findByKycStatus(KYCStatus.PENDING);
    }

    @Transactional
    public User updateKYCStatus(Long userId, KYCStatus status) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        KYCDocument kycDocument = kycDocumentRepository.findByUser(user)
                .orElseThrow(() -> new RuntimeException("KYC documents not found"));

        user.setKycStatus(status);
        User updatedUser = userRepository.save(user);

        kycDocument.setStatus(status);
        kycDocument.setReviewedAt(LocalDateTime.now());
        kycDocumentRepository.save(kycDocument);

        auditLogService.logAction("KYC_STATUS_UPDATE",
                String.format("KYC status updated to %s for user: %s", status, user.getPhoneNumber()),
                user.getPhoneNumber(), "admin", "KYC", kycDocument.getId(), true);

        return updatedUser;
    }

    public List<Card> getAllCards() {
        return cardRepository.findAll();
    }

    public List<Transaction> getTransactionsByUser(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));
        return transactionRepository.findByUser(user);
    }

    public Object getDashboardStats() {
        Map<String, Object> stats = new HashMap<>();

        // User statistics
        stats.put("totalUsers", userRepository.count());
        stats.put("activeUsers", userRepository.findByIsActiveTrue().size());
        stats.put("pendingKYC", userRepository.countByKycStatus(KYCStatus.PENDING));
        stats.put("approvedKYC", userRepository.countByKycStatus(KYCStatus.APPROVED));

        // Card statistics
        stats.put("totalCards", cardRepository.countAllCards());
        stats.put("activeCards", cardRepository.countActiveCards());
        stats.put("blockedCards", cardRepository.countBlockedCards());

        // Transaction statistics
        LocalDateTime todayStart = LocalDateTime.now().withHour(0).withMinute(0).withSecond(0);
        LocalDateTime todayEnd = LocalDateTime.now().withHour(23).withMinute(59).withSecond(59);

        stats.put("todayTransactions", transactionRepository.countTransactionsInPeriod(todayStart, todayEnd));
        stats.put("todayVolume", transactionRepository.getTotalTransactionVolumeInPeriod(todayStart, todayEnd));

        // Financial statistics
        stats.put("totalSystemBalance", walletRepository.getTotalSystemBalance());
        stats.put("totalSystemDebt", creditLedgerRepository.getTotalSystemDebt());
        stats.put("totalCreditLimit", creditLedgerRepository.getTotalCreditLimit());

        // Revenue statistics
        stats.put("todayFees", transactionRepository.getTotalFeesInPeriod(todayStart, todayEnd));

        return stats;
    }

    public Object getTransactionReport(String startDate, String endDate) {
        LocalDateTime start = LocalDateTime.parse(startDate + "T00:00:00");
        LocalDateTime end = LocalDateTime.parse(endDate + "T23:59:59");

        Map<String, Object> report = new HashMap<>();

        // Transaction counts by type
        List<Object[]> transactionStats = transactionRepository.getTransactionStatsByType(start, end);
        Map<String, Object> typeStats = new HashMap<>();
        for (Object[] stat : transactionStats) {
            TransactionType type = (TransactionType) stat[0];
            Long count = (Long) stat[1];
            BigDecimal volume = (BigDecimal) stat[2];

            Map<String, Object> typeData = new HashMap<>();
            typeData.put("count", count);
            typeData.put("volume", volume);
            typeStats.put(type.toString(), typeData);
        }
        report.put("transactionsByType", typeStats);

        // Merchant statistics
        List<Object[]> merchantStats = transactionRepository.getTransactionStatsByMerchant(start, end);
        Map<String, Object> merchantData = new HashMap<>();
        for (Object[] stat : merchantStats) {
            String merchantId = (String) stat[0];
            Long count = (Long) stat[1];
            BigDecimal volume = (BigDecimal) stat[2];

            Map<String, Object> merchantInfo = new HashMap<>();
            merchantInfo.put("count", count);
            merchantInfo.put("volume", volume);
            merchantData.put(merchantId, merchantInfo);
        }
        report.put("merchantActivity", merchantData);

        // Failed transactions analysis
        List<Object[]> failedStats = transactionRepository.getFailedTransactionsByType(start, end);
        Map<String, Long> failedData = new HashMap<>();
        for (Object[] stat : failedStats) {
            TransactionType type = (TransactionType) stat[0];
            Long count = (Long) stat[1];
            failedData.put(type.toString(), count);
        }
        report.put("failedTransactions", failedData);

        // Revenue summary
        BigDecimal totalFees = transactionRepository.getTotalFeesInPeriod(start, end);
        report.put("totalFees", totalFees);

        return report;
    }

    @Transactional
    public void suspendUser(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        user.setSuspended(true);
        userRepository.save(user);

        // Also suspend credit if applicable
        CreditLedger creditLedger = creditLedgerRepository.findByUser(user).orElse(null);
        if (creditLedger != null) {
            creditLedger.setSuspended(true);
            creditLedgerRepository.save(creditLedger);
        }

        auditLogService.logAction("USER_SUSPENDED",
                String.format("User suspended: %s", user.getPhoneNumber()),
                user.getPhoneNumber(), "admin", "USER", user.getId(), true);
    }

    @Transactional
    public void unsuspendUser(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        user.setSuspended(false);
        userRepository.save(user);

        // Also unsuspend credit if applicable
        CreditLedger creditLedger = creditLedgerRepository.findByUser(user).orElse(null);
        if (creditLedger != null) {
            creditLedger.setSuspended(false);
            creditLedger.setSuspensionLiftedAt(LocalDateTime.now());
            creditLedgerRepository.save(creditLedger);
        }

        auditLogService.logAction("USER_UNSUSPENDED",
                String.format("User unsuspended: %s", user.getPhoneNumber()),
                user.getPhoneNumber(), "admin", "USER", user.getId(), true);
    }

    @Transactional
    public void blockCard(Long cardId) {
        Card card = cardRepository.findById(cardId)
                .orElseThrow(() -> new RuntimeException("Card not found"));

        card.setBlocked(true);
        cardRepository.save(card);

        auditLogService.logAction("CARD_BLOCKED",
                String.format("Card blocked: %s", card.getMaskedCardNumber()),
                card.getUser().getPhoneNumber(), "admin", "CARD", card.getId(), true);
    }

    @Transactional
    public void unblockCard(Long cardId) {
        Card card = cardRepository.findById(cardId)
                .orElseThrow(() -> new RuntimeException("Card not found"));

        card.setBlocked(false);
        cardRepository.save(card);

        auditLogService.logAction("CARD_UNBLOCKED",
                String.format("Card unblocked: %s", card.getMaskedCardNumber()),
                card.getUser().getPhoneNumber(), "admin", "CARD", card.getId(), true);
    }

    @Transactional
    public void updateUserCreditLimit(Long userId, BigDecimal newLimit) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        CreditLedger creditLedger = creditLedgerRepository.findByUser(user)
                .orElseThrow(() -> new RuntimeException("Credit ledger not found"));

        BigDecimal oldLimit = creditLedger.getCreditLimit();
        creditLedger.setCreditLimit(newLimit);
        creditLedgerRepository.save(creditLedger);

        auditLogService.logAction("CREDIT_LIMIT_UPDATED",
                String.format("Credit limit updated for user %s: %s -> %s",
                        user.getPhoneNumber(), oldLimit, newLimit),
                user.getPhoneNumber(), "admin", "CREDIT_LEDGER", creditLedger.getId(), true);
    }

    public List<KYCDocument> getPendingKYCDocuments() {
        return kycDocumentRepository.findByStatus(KYCStatus.PENDING);
    }

    @Transactional
    public void approveKYCDocument(Long kycId, String adminUsername) {
        KYCDocument kycDocument = kycDocumentRepository.findById(kycId)
                .orElseThrow(() -> new RuntimeException("KYC document not found"));

        kycDocument.setStatus(KYCStatus.APPROVED);
        kycDocument.setReviewedAt(LocalDateTime.now());
        kycDocument.setReviewedBy(adminUsername);
        kycDocumentRepository.save(kycDocument);

        // Update user KYC status
        User user = kycDocument.getUser();
        user.setKycStatus(KYCStatus.APPROVED);
        userRepository.save(user);

        auditLogService.logAction("KYC_APPROVED",
                String.format("KYC approved for user: %s", user.getPhoneNumber()),
                user.getPhoneNumber(), adminUsername, "KYC", kycDocument.getId(), true);
    }

    @Transactional
    public void rejectKYCDocument(Long kycId, String rejectionReason, String adminUsername) {
        KYCDocument kycDocument = kycDocumentRepository.findById(kycId)
                .orElseThrow(() -> new RuntimeException("KYC document not found"));

        kycDocument.setStatus(KYCStatus.REJECTED);
        kycDocument.setRejectionReason(rejectionReason);
        kycDocument.setReviewedAt(LocalDateTime.now());
        kycDocument.setReviewedBy(adminUsername);
        kycDocumentRepository.save(kycDocument);

        // Update user KYC status
        User user = kycDocument.getUser();
        user.setKycStatus(KYCStatus.REJECTED);
        userRepository.save(user);

        auditLogService.logAction("KYC_REJECTED",
                String.format("KYC rejected for user %s: %s", user.getPhoneNumber(), rejectionReason),
                user.getPhoneNumber(), adminUsername, "KYC", kycDocument.getId(), true);
    }

    public List<CreditLedger> getHighRiskAccounts() {
        return creditLedgerRepository.findHighUtilizationAccounts();
    }

    public List<Transaction> getRecentFailedTransactions() {
        LocalDateTime cutoff = LocalDateTime.now().minusHours(24);
        return transactionRepository.findByStatus(TransactionStatus.FAILED).stream()
                .filter(t -> t.getCreatedAt().isAfter(cutoff))
                .toList();
    }
}