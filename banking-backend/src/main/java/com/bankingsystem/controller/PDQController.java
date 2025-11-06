package com.bankingsystem.controller;

import com.bankingsystem.dto.request.PDQAuthorizationRequest;
import com.bankingsystem.dto.response.ApiResponse;
import com.bankingsystem.dto.response.PDQResponse;
import com.bankingsystem.service.PDQService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/pdq")
@RequiredArgsConstructor
public class PDQController {

    private final PDQService pdqService;

    @PostMapping("/authorize")
    public ResponseEntity<ApiResponse<PDQResponse>> authorizeTransaction(
            @Valid @RequestBody PDQAuthorizationRequest request) {
        PDQResponse response = pdqService.processAuthorization(request);
        return ResponseEntity.ok(ApiResponse.success("Authorization processed", response));
    }

    @PostMapping("/complete")
    public ResponseEntity<ApiResponse<PDQResponse>> completeTransaction(
            @RequestParam String transactionId,
            @RequestParam String authorizationCode) {
        PDQResponse response = pdqService.completeTransaction(transactionId, authorizationCode);
        return ResponseEntity.ok(ApiResponse.success("Transaction completed", response));
    }

    @PostMapping("/void")
    public ResponseEntity<ApiResponse<PDQResponse>> voidTransaction(
            @RequestParam String transactionId) {
        PDQResponse response = pdqService.voidTransaction(transactionId);
        return ResponseEntity.ok(ApiResponse.success("Transaction voided", response));
    }

    @GetMapping("/status/{transactionId}")
    public ResponseEntity<ApiResponse<PDQResponse>> getTransactionStatus(@PathVariable String transactionId) {
        PDQResponse response = pdqService.getTransactionStatus(transactionId);
        return ResponseEntity.ok(ApiResponse.success("Transaction status retrieved", response));
    }

    @PostMapping("/batch-settlement")
    public ResponseEntity<ApiResponse<String>> processBatchSettlement() {
        pdqService.processBatchSettlement();
        return ResponseEntity.ok(ApiResponse.success("Batch settlement processed", null));
    }
}