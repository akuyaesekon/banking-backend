package com.bankingsystem.controller;

import com.bankingsystem.dto.response.ApiResponse;
import com.bankingsystem.dto.response.WalletResponse;
import com.bankingsystem.service.WalletService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;

@RestController
@RequestMapping("/api/v1/wallets")
@RequiredArgsConstructor
public class WalletController {

    private final WalletService walletService;

    @GetMapping("/user/{userId}")
    public ResponseEntity<ApiResponse<WalletResponse>> getUserWallet(@PathVariable Long userId) {
        WalletResponse wallet = walletService.getUserWallet(userId);
        return ResponseEntity.ok(ApiResponse.success("Wallet retrieved successfully", wallet));
    }

    @GetMapping("/{walletId}/balance")
    public ResponseEntity<ApiResponse<BigDecimal>> getWalletBalance(@PathVariable Long walletId) {
        BigDecimal balance = walletService.getWalletBalance(walletId);
        return ResponseEntity.ok(ApiResponse.success("Wallet balance retrieved successfully", balance));
    }

    @PostMapping("/{walletId}/topup")
    public ResponseEntity<ApiResponse<String>> topUpWallet(
            @PathVariable Long walletId,
            @RequestParam BigDecimal amount) {
        walletService.topUpWallet(walletId, amount);
        return ResponseEntity.ok(ApiResponse.success("Wallet topped up successfully", null));
    }

    @GetMapping("/{walletId}/transactions")
    public ResponseEntity<ApiResponse<Object>> getWalletTransactions(
            @PathVariable Long walletId,
            @RequestParam(defaultValue = "10") int limit) {
        Object transactions = walletService.getWalletTransactions(walletId, limit);
        return ResponseEntity.ok(ApiResponse.success("Wallet transactions retrieved successfully", transactions));
    }

    @GetMapping("/user/{userId}/credit-info")
    public ResponseEntity<ApiResponse<Object>> getCreditInformation(@PathVariable Long userId) {
        Object creditInfo = walletService.getCreditInformation(userId);
        return ResponseEntity.ok(ApiResponse.success("Credit information retrieved successfully", creditInfo));
    }
}