package com.bankingsystem.controller;

import com.bankingsystem.dto.response.ApiResponse;
import com.bankingsystem.model.User;
import com.bankingsystem.model.Card;
import com.bankingsystem.model.Transaction;
import com.bankingsystem.model.enums.KYCStatus;
import com.bankingsystem.service.AdminService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin")
@RequiredArgsConstructor
public class AdminController {

    private final AdminService adminService;

    @GetMapping("/users")
    public ResponseEntity<ApiResponse<List<User>>> getAllUsers() {
        List<User> users = adminService.getAllUsers();
        return ResponseEntity.ok(ApiResponse.success("All users retrieved successfully", users));
    }

    @GetMapping("/users/kyc-pending")
    public ResponseEntity<ApiResponse<List<User>>> getPendingKYCUsers() {
        List<User> users = adminService.getPendingKYCUsers();
        return ResponseEntity.ok(ApiResponse.success("Pending KYC users retrieved successfully", users));
    }

    @PutMapping("/users/{userId}/kyc-status")
    public ResponseEntity<ApiResponse<User>> updateKYCStatus(
            @PathVariable Long userId,
            @RequestParam KYCStatus status) {
        User user = adminService.updateKYCStatus(userId, status);
        return ResponseEntity.ok(ApiResponse.success("KYC status updated successfully", user));
    }

    @GetMapping("/cards")
    public ResponseEntity<ApiResponse<List<Card>>> getAllCards() {
        List<Card> cards = adminService.getAllCards();
        return ResponseEntity.ok(ApiResponse.success("All cards retrieved successfully", cards));
    }

    @GetMapping("/transactions/user/{userId}")
    public ResponseEntity<ApiResponse<List<Transaction>>> getUserTransactions(@PathVariable Long userId) {
        List<Transaction> transactions = adminService.getTransactionsByUser(userId);
        return ResponseEntity.ok(ApiResponse.success("User transactions retrieved successfully", transactions));
    }

    @GetMapping("/dashboard/stats")
    public ResponseEntity<ApiResponse<Object>> getDashboardStats() {
        Object stats = adminService.getDashboardStats();
        return ResponseEntity.ok(ApiResponse.success("Dashboard stats retrieved successfully", stats));
    }

    @GetMapping("/reports/transactions")
    public ResponseEntity<ApiResponse<Object>> getTransactionReport(
            @RequestParam String startDate,
            @RequestParam String endDate) {
        Object report = adminService.getTransactionReport(startDate, endDate);
        return ResponseEntity.ok(ApiResponse.success("Transaction report generated successfully", report));
    }

    @PutMapping("/users/{userId}/suspend")
    public ResponseEntity<ApiResponse<String>> suspendUser(@PathVariable Long userId) {
        adminService.suspendUser(userId);
        return ResponseEntity.ok(ApiResponse.success("User suspended successfully", null));
    }

    @PutMapping("/users/{userId}/unsuspend")
    public ResponseEntity<ApiResponse<String>> unsuspendUser(@PathVariable Long userId) {
        adminService.unsuspendUser(userId);
        return ResponseEntity.ok(ApiResponse.success("User unsuspended successfully", null));
    }

    @PutMapping("/cards/{cardId}/block")
    public ResponseEntity<ApiResponse<String>> blockCard(@PathVariable Long cardId) {
        adminService.blockCard(cardId);
        return ResponseEntity.ok(ApiResponse.success("Card blocked successfully", null));
    }

    @PutMapping("/cards/{cardId}/unblock")
    public ResponseEntity<ApiResponse<String>> unblockCard(@PathVariable Long cardId) {
        adminService.unblockCard(cardId);
        return ResponseEntity.ok(ApiResponse.success("Card unblocked successfully", null));
    }
}