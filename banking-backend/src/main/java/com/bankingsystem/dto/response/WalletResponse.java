package com.bankingsystem.dto.response;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class WalletResponse {

    private Long id;
    private Long userId;
    private BigDecimal balance;
    private BigDecimal availableBalance;
    private BigDecimal lockedAmount;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    // Transaction summary
    private Long totalTransactions;
    private BigDecimal totalDeposits;
    private BigDecimal totalWithdrawals;
}