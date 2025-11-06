package com.bankingsystem.repository;

import com.bankingsystem.model.Transaction;
import com.bankingsystem.model.User;
import com.bankingsystem.model.enums.TransactionStatus;
import com.bankingsystem.model.enums.TransactionType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface TransactionRepository extends JpaRepository<Transaction, Long> {

    // Basic queries
    Optional<Transaction> findByTransactionId(String transactionId);
    Optional<Transaction> findByReference(String reference);
    List<Transaction> findByUser(User user);
    List<Transaction> findByUserId(Long userId);

    // Add the missing method for ordered transactions
    List<Transaction> findByUserIdOrderByCreatedAtDesc(Long userId);

    // Card-related queries
    List<Transaction> findByCardNumber(String cardNumber);
    List<Transaction> findByCardNumberAndStatus(String cardNumber, TransactionStatus status);

    // Status-based queries
    List<Transaction> findByStatus(TransactionStatus status);
    List<Transaction> findByStatusIn(List<TransactionStatus> statuses);

    // Type-based queries
    List<Transaction> findByType(TransactionType type);
    List<Transaction> findByTypeAndStatus(TransactionType type, TransactionStatus status);

    // Date range queries
    List<Transaction> findByCreatedAtBetween(LocalDateTime start, LocalDateTime end);
    List<Transaction> findByCreatedAtAfter(LocalDateTime date);
    List<Transaction> findByCreatedAtBefore(LocalDateTime date);

    // Merchant queries
    List<Transaction> findByMerchantId(String merchantId);
    List<Transaction> findByTerminalId(String terminalId);

    // Paginated queries
    Page<Transaction> findByUserId(Long userId, Pageable pageable);
    Page<Transaction> findByCardNumber(String cardNumber, Pageable pageable);
    Page<Transaction> findByStatus(TransactionStatus status, Pageable pageable);

    // Add paginated version with ordering
    Page<Transaction> findByUserIdOrderByCreatedAtDesc(Long userId, Pageable pageable);

    // Complex search queries
    @Query("SELECT t FROM Transaction t WHERE " +
            "t.user.id = :userId AND " +
            "(:type IS NULL OR t.type = :type) AND " +
            "(:status IS NULL OR t.status = :status) AND " +
            "t.createdAt BETWEEN :startDate AND :endDate")
    List<Transaction> findUserTransactionsWithFilters(
            @Param("userId") Long userId,
            @Param("type") TransactionType type,
            @Param("status") TransactionStatus status,
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate);

    // Statistics and reporting
    @Query("SELECT COUNT(t) FROM Transaction t WHERE t.createdAt BETWEEN :start AND :end")
    long countTransactionsInPeriod(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    @Query("SELECT SUM(t.amount) FROM Transaction t WHERE t.status = 'COMPLETED' AND t.createdAt BETWEEN :start AND :end")
    BigDecimal getTotalTransactionVolumeInPeriod(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    @Query("SELECT t.type, COUNT(t), SUM(t.amount) FROM Transaction t WHERE t.createdAt BETWEEN :start AND :end AND t.status = 'COMPLETED' GROUP BY t.type")
    List<Object[]> getTransactionStatsByType(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    @Query("SELECT t.merchantId, COUNT(t), SUM(t.amount) FROM Transaction t WHERE t.createdAt BETWEEN :start AND :end AND t.status = 'COMPLETED' GROUP BY t.merchantId")
    List<Object[]> getTransactionStatsByMerchant(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    // Failed transactions analysis
    @Query("SELECT t.type, COUNT(t) FROM Transaction t WHERE t.status = 'FAILED' AND t.createdAt BETWEEN :start AND :end GROUP BY t.type")
    List<Object[]> getFailedTransactionsByType(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    // Find pending transactions that need processing
    @Query("SELECT t FROM Transaction t WHERE t.status = 'PENDING' AND t.createdAt < :cutoffTime")
    List<Transaction> findStuckPendingTransactions(@Param("cutoffTime") LocalDateTime cutoffTime);

    // Revenue calculations
    @Query("SELECT SUM(t.fee) FROM Transaction t WHERE t.status = 'COMPLETED' AND t.createdAt BETWEEN :start AND :end")
    BigDecimal getTotalFeesInPeriod(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    // User transaction summary
    @Query("SELECT COUNT(t), SUM(t.amount), SUM(t.fee) FROM Transaction t WHERE t.user.id = :userId AND t.status = 'COMPLETED' AND t.createdAt BETWEEN :start AND :end")
    List<Object[]> getUserTransactionSummary(
            @Param("userId") Long userId,
            @Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end);

    // Additional useful queries for wallet operations
    @Query("SELECT t FROM Transaction t WHERE t.user.id = :userId AND t.type IN :types ORDER BY t.createdAt DESC")
    List<Transaction> findByUserIdAndTypeInOrderByCreatedAtDesc(
            @Param("userId") Long userId,
            @Param("types") List<TransactionType> types);

    @Query("SELECT t FROM Transaction t WHERE t.user.id = :userId AND t.createdAt >= :since ORDER BY t.createdAt DESC")
    List<Transaction> findRecentTransactionsByUserId(
            @Param("userId") Long userId,
            @Param("since") LocalDateTime since);

    // Get transactions with amount greater than specified
    List<Transaction> findByUserIdAndAmountGreaterThan(Long userId, BigDecimal amount);
}