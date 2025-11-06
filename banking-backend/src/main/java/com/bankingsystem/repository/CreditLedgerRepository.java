package com.bankingsystem.repository;

import com.bankingsystem.model.CreditLedger;
import com.bankingsystem.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface CreditLedgerRepository extends JpaRepository<CreditLedger, Long> {

    // Basic queries
    Optional<CreditLedger> findByUser(User user);
    Optional<CreditLedger> findByUserId(Long userId);

    // Debt-related queries
    List<CreditLedger> findByCurrentDebtGreaterThan(BigDecimal amount);
    List<CreditLedger> findByCurrentDebtGreaterThanEqual(BigDecimal amount);

    @Query("SELECT cl FROM CreditLedger cl WHERE cl.currentDebt > 0")
    List<CreditLedger> findAllWithDebt();

    @Query("SELECT cl FROM CreditLedger cl WHERE cl.currentDebt > cl.creditLimit * 0.8") // 80% of limit
    List<CreditLedger> findHighUtilizationAccounts();

    // Suspension queries
    List<CreditLedger> findByIsSuspendedTrue();
    List<CreditLedger> findByIsSuspendedFalse();

    // Credit limit queries
    List<CreditLedger> findByCreditLimitGreaterThan(BigDecimal limit);
    List<CreditLedger> findByCreditLimitLessThan(BigDecimal limit);

    // Available credit queries
    @Query("SELECT cl FROM CreditLedger cl WHERE cl.availableCredit >= :minAmount AND cl.isSuspended = false")
    List<CreditLedger> findUsersWithAvailableCredit(@Param("minAmount") BigDecimal minAmount);

    @Query("SELECT cl FROM CreditLedger cl WHERE cl.availableCredit < :threshold AND cl.isSuspended = false")
    List<CreditLedger> findUsersWithLowAvailableCredit(@Param("threshold") BigDecimal threshold);

    // Update operations
    @Modifying
    @Query("UPDATE CreditLedger cl SET cl.currentDebt = cl.currentDebt + :amount, cl.availableCredit = cl.creditLimit - (cl.currentDebt + :amount) WHERE cl.user.id = :userId AND (cl.creditLimit - (cl.currentDebt + :amount)) >= 0")
    int addToDebt(@Param("userId") Long userId, @Param("amount") BigDecimal amount);

    @Modifying
    @Query("UPDATE CreditLedger cl SET cl.currentDebt = cl.currentDebt - :amount, cl.availableCredit = cl.creditLimit - (cl.currentDebt - :amount) WHERE cl.user.id = :userId AND cl.currentDebt >= :amount")
    int reduceDebt(@Param("userId") Long userId, @Param("amount") BigDecimal amount);

    @Modifying
    @Query("UPDATE CreditLedger cl SET cl.creditLimit = :newLimit, cl.availableCredit = :newLimit - cl.currentDebt WHERE cl.user.id = :userId")
    int updateCreditLimit(@Param("userId") Long userId, @Param("newLimit") BigDecimal newLimit);

    @Modifying
    @Query("UPDATE CreditLedger cl SET cl.isSuspended = :suspended, cl.suspensionLiftedAt = CASE WHEN :suspended = false THEN :now ELSE null END WHERE cl.user.id = :userId")
    int updateSuspensionStatus(
            @Param("userId") Long userId,
            @Param("suspended") boolean suspended,
            @Param("now") LocalDateTime now);

    @Modifying
    @Query("UPDATE CreditLedger cl SET cl.interestRate = :interestRate WHERE cl.user.id = :userId")
    int updateInterestRate(@Param("userId") Long userId, @Param("interestRate") BigDecimal interestRate);

    // Batch operations for interest calculation
    @Modifying
    @Query("UPDATE CreditLedger cl SET cl.currentDebt = cl.currentDebt + (cl.currentDebt * cl.interestRate / 100), cl.availableCredit = cl.creditLimit - (cl.currentDebt + (cl.currentDebt * cl.interestRate / 100)) WHERE cl.currentDebt > 0 AND cl.isSuspended = false")
    int applyMonthlyInterest();

    // Statistics and reporting
    @Query("SELECT SUM(cl.currentDebt) FROM CreditLedger cl")
    BigDecimal getTotalSystemDebt();

    @Query("SELECT SUM(cl.creditLimit) FROM CreditLedger cl")
    BigDecimal getTotalCreditLimit();

    @Query("SELECT AVG(cl.creditLimit) FROM CreditLedger cl WHERE cl.creditLimit > 0")
    BigDecimal getAverageCreditLimit();

    @Query("SELECT COUNT(cl) FROM CreditLedger cl WHERE cl.currentDebt > 0")
    long countAccountsWithDebt();

    @Query("SELECT COUNT(cl) FROM CreditLedger cl WHERE cl.isSuspended = true")
    long countSuspendedAccounts();

    @Query("SELECT SUM(cl.currentDebt) FROM CreditLedger cl WHERE cl.isSuspended = true")
    BigDecimal getTotalDebtFromSuspendedAccounts();

    // Credit utilization statistics
    @Query("SELECT AVG((cl.currentDebt / cl.creditLimit) * 100) FROM CreditLedger cl WHERE cl.creditLimit > 0 AND cl.currentDebt > 0")
    Double getAverageCreditUtilization();

    @Query("SELECT COUNT(cl) FROM CreditLedger cl WHERE (cl.currentDebt / cl.creditLimit) * 100 > :utilizationThreshold AND cl.creditLimit > 0")
    long countHighUtilizationAccounts(@Param("utilizationThreshold") Double utilizationThreshold);

    // Find overdue accounts (debt > 0 and suspended)
    @Query("SELECT cl FROM CreditLedger cl WHERE cl.currentDebt > 0 AND cl.isSuspended = true")
    List<CreditLedger> findOverdueAccounts();

    // Find accounts eligible for credit limit increase - FIXED
    @Query("SELECT cl FROM CreditLedger cl WHERE cl.currentDebt = 0 AND cl.isSuspended = false AND cl.createdAt < :cutoffDate")
    List<CreditLedger> findAccountsEligibleForLimitIncrease(@Param("cutoffDate") LocalDateTime cutoffDate);

    // Debt aging analysis
    @Query("SELECT " +
            "SUM(CASE WHEN cl.currentDebt <= 1000 THEN cl.currentDebt ELSE 0 END), " +
            "SUM(CASE WHEN cl.currentDebt > 1000 AND cl.currentDebt <= 5000 THEN cl.currentDebt ELSE 0 END), " +
            "SUM(CASE WHEN cl.currentDebt > 5000 AND cl.currentDebt <= 10000 THEN cl.currentDebt ELSE 0 END), " +
            "SUM(CASE WHEN cl.currentDebt > 10000 THEN cl.currentDebt ELSE 0 END) " +
            "FROM CreditLedger cl WHERE cl.currentDebt > 0")
    List<Object[]> getDebtAgingAnalysis();

    // User type based credit statistics
    @Query("SELECT u.userType, SUM(cl.currentDebt), SUM(cl.creditLimit), AVG(cl.currentDebt) " +
            "FROM CreditLedger cl JOIN cl.user u " +
            "GROUP BY u.userType")
    List<Object[]> getCreditStatsByUserType();

    // Find users with credit limit above threshold
    @Query("SELECT cl FROM CreditLedger cl WHERE cl.creditLimit >= :minLimit ORDER BY cl.creditLimit DESC")
    List<CreditLedger> findUsersWithHighCreditLimits(@Param("minLimit") BigDecimal minLimit);

    // Cleanup zero balance accounts (optional maintenance)
    @Modifying
    @Query("DELETE FROM CreditLedger cl WHERE cl.currentDebt = 0 AND cl.creditLimit = 0 AND cl.createdAt < :cutoffDate")
    int cleanupZeroBalanceAccounts(@Param("cutoffDate") LocalDateTime cutoffDate);

    // Default method for backward compatibility
    default List<CreditLedger> findAccountsEligibleForLimitIncrease() {
        LocalDateTime cutoffDate = LocalDateTime.now().minusDays(90);
        return findAccountsEligibleForLimitIncrease(cutoffDate);
    }
}