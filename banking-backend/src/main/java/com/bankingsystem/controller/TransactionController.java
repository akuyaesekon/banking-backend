package com.bankingsystem.controller;

import com.bankingsystem.dto.request.TransactionRequest;
import com.bankingsystem.dto.response.ApiResponse;
import com.bankingsystem.dto.response.TransactionResponse;
import com.bankingsystem.service.TransactionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/transactions")
@RequiredArgsConstructor
public class TransactionController {

    private final TransactionService transactionService;

    @PostMapping("/fuel")
    public ResponseEntity<ApiResponse<TransactionResponse>> processFuelTransaction(
            @Valid @RequestBody TransactionRequest request) {
        TransactionResponse response = transactionService.processFuelTransaction(request);
        return ResponseEntity.ok(ApiResponse.success("Fuel transaction processed successfully", response));
    }

    @PostMapping("/repayment")
    public ResponseEntity<ApiResponse<TransactionResponse>> processRepayment(
            @Valid @RequestBody TransactionRequest request) {
        TransactionResponse response = transactionService.processRepayment(request);
        return ResponseEntity.ok(ApiResponse.success("Repayment processed successfully", response));
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<ApiResponse<List<TransactionResponse>>> getUserTransactions(
            @PathVariable Long userId,
            @RequestParam(defaultValue = "10") int limit) {
        List<TransactionResponse> transactions = transactionService.getUserTransactions(userId, limit);
        return ResponseEntity.ok(ApiResponse.success("User transactions retrieved successfully", transactions));
    }

    @GetMapping("/{transactionId}")
    public ResponseEntity<ApiResponse<TransactionResponse>> getTransactionById(@PathVariable Long transactionId) {
        TransactionResponse transaction = transactionService.getTransactionById(transactionId);
        return ResponseEntity.ok(ApiResponse.success("Transaction retrieved successfully", transaction));
    }

    @GetMapping("/card/{cardNumber}")
    public ResponseEntity<ApiResponse<List<TransactionResponse>>> getCardTransactions(
            @PathVariable String cardNumber,
            @RequestParam(defaultValue = "10") int limit) {
        List<TransactionResponse> transactions = transactionService.getCardTransactions(cardNumber, limit);
        return ResponseEntity.ok(ApiResponse.success("Card transactions retrieved successfully", transactions));
    }

    @PostMapping("/{transactionId}/reverse")
    public ResponseEntity<ApiResponse<String>> reverseTransaction(@PathVariable Long transactionId) {
        transactionService.reverseTransaction(transactionId);
        return ResponseEntity.ok(ApiResponse.success("Transaction reversed successfully", null));
    }
}