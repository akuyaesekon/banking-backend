package com.bankingsystem.controller;

import com.bankingsystem.dto.request.KYCDocumentRequest;
import com.bankingsystem.dto.response.ApiResponse;
import com.bankingsystem.model.KYCDocument;
import com.bankingsystem.model.enums.KYCStatus;
import com.bankingsystem.service.KYCService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/kyc")
@RequiredArgsConstructor
public class KYCController {

    private final KYCService kycService;

    @PostMapping("/{userId}/documents")
    public ResponseEntity<ApiResponse<String>> submitKYCDocuments(
            @PathVariable Long userId,
            @Valid @RequestBody KYCDocumentRequest request) {
        kycService.submitKYCDocuments(userId, request);
        return ResponseEntity.ok(ApiResponse.success("KYC documents submitted successfully", null));
    }

    @GetMapping("/{userId}/documents")
    public ResponseEntity<ApiResponse<List<KYCDocument>>> getUserKYCDocuments(@PathVariable Long userId) {
        List<KYCDocument> documents = kycService.getUserKYCDocuments(userId);
        return ResponseEntity.ok(ApiResponse.success("KYC documents retrieved successfully", documents));
    }

    @PostMapping("/{userId}/verify-phone")
    public ResponseEntity<ApiResponse<String>> verifyPhoneOwnership(@PathVariable Long userId) {
        kycService.initiatePhoneVerification(userId);
        return ResponseEntity.ok(ApiResponse.success("Phone verification initiated", null));
    }

    @PostMapping("/{userId}/confirm-phone")
    public ResponseEntity<ApiResponse<String>> confirmPhoneVerification(
            @PathVariable Long userId,
            @RequestParam String verificationCode) {
        kycService.confirmPhoneVerification(userId, verificationCode);
        return ResponseEntity.ok(ApiResponse.success("Phone verified successfully", null));
    }

    @GetMapping("/{userId}/status")
    public ResponseEntity<ApiResponse<KYCStatus>> getKYCStatus(@PathVariable Long userId) {
        KYCStatus status = kycService.getKYCStatus(userId);
        return ResponseEntity.ok(ApiResponse.success("KYC status retrieved successfully", status));
    }
}