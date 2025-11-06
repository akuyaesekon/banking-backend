package com.bankingsystem.repository;

import com.bankingsystem.model.Wallet;
import com.bankingsystem.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Repository
public interface WalletRepository extends JpaRepository<Wallet, Long> {

    // Basic queries
    Optional<Wallet> findByUser(User user);
    Optional<Wallet> findByUserId(Long userId);

    // Balance queries
    @Query("SELECT w.balance FROM Wallet w WHERE w.user.id = :userId")
    Optional<BigDecimal> findBalanceByUserId(@Param("userId") Long userId);

    @Query("SELECT w.availableBalance FROM Wallet w WHERE w.user.id = :userId")
    Optional<BigDecimal> findAvailableBalanceByUserId(@Param("userId") Long userId);

    // Update operations with @Modifying
    @Modifying
    @Query("UPDATE Wallet w SET w.balance = w.balance + :amount, w.availableBalance = w.availableBalance + :amount WHERE w.user.id = :userId")
    void addToBalance(@Param("userId") Long userId, @Param("amount") BigDecimal amount);

    @Modifying
    @Query("UPDATE Wallet w SET w.balance = w.balance - :amount, w.availableBalance = w.availableBalance - :amount WHERE w.user.id = :userId AND w.availableBalance >= :amount")
    int deductFromBalance(@Param("userId") Long userId, @Param("amount") BigDecimal amount);

    @Modifying
    @Query("UPDATE Wallet w SET w.lockedAmount = w.lockedAmount + :amount, w.availableBalance = w.availableBalance - :amount WHERE w.user.id = :userId AND w.availableBalance >= :amount")
    int lockAmount(@Param("userId") Long userId, @Param("amount") BigDecimal amount);

    @Modifying
    @Query("UPDATE Wallet w SET w.lockedAmount = w.lockedAmount - :amount, w.availableBalance = w.availableBalance + :amount WHERE w.user.id = :userId AND w.lockedAmount >= :amount")
    int unlockAmount(@Param("userId") Long userId, @Param("amount") BigDecimal amount);

    // Find wallets with minimum balance
    @Query("SELECT w FROM Wallet w WHERE w.balance > :minBalance")
    List<Wallet> findWalletsWithBalanceGreaterThan(@Param("minBalance") BigDecimal minBalance);

    // Statistics
    @Query("SELECT SUM(w.balance) FROM Wallet w")
    BigDecimal getTotalSystemBalance();

    @Query("SELECT COUNT(w) FROM Wallet w WHERE w.balance > 0")
    long countWalletsWithBalance();

    @Query("SELECT AVG(w.balance) FROM Wallet w WHERE w.balance > 0")
    BigDecimal getAverageWalletBalance();
}