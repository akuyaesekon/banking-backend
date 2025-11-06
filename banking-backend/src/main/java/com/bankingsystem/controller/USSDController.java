package com.bankingsystem.controller;

import com.bankingsystem.dto.request.USSDRequest;
import com.bankingsystem.dto.response.ApiResponse;
import com.bankingsystem.dto.response.USSDResponse;
import com.bankingsystem.service.USSDService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/ussd")
@RequiredArgsConstructor
public class USSDController {

    private final USSDService ussdService;

    @PostMapping("/process")
    public ResponseEntity<ApiResponse<USSDResponse>> processUSSDRequest(@RequestBody USSDRequest request) {
        USSDResponse response = ussdService.processRequest(request);
        return ResponseEntity.ok(ApiResponse.success("USSD request processed", response));
    }

    @GetMapping("/menu")
    public ResponseEntity<ApiResponse<String>> getUSSDMenu() {
        String menu = ussdService.getUSSDMenu();
        return ResponseEntity.ok(ApiResponse.success("USSD menu retrieved", menu));
    }

    @PostMapping("/register")
    public ResponseEntity<ApiResponse<USSDResponse>> registerViaUSSD(@RequestBody USSDRequest request) {
        USSDResponse response = ussdService.registerUser(request);
        return ResponseEntity.ok(ApiResponse.success("User registration via USSD", response));
    }

    @PostMapping("/check-balance")
    public ResponseEntity<ApiResponse<USSDResponse>> checkBalance(@RequestBody USSDRequest request) {
        USSDResponse response = ussdService.checkBalance(request);
        return ResponseEntity.ok(ApiResponse.success("Balance check via USSD", response));
    }

    @PostMapping("/repay-loan")
    public ResponseEntity<ApiResponse<USSDResponse>> repayLoan(@RequestBody USSDRequest request) {
        USSDResponse response = ussdService.repayLoan(request);
        return ResponseEntity.ok(ApiResponse.success("Loan repayment via USSD", response));
    }

    @PostMapping("/fuel-history")
    public ResponseEntity<ApiResponse<USSDResponse>> getFuelHistory(@RequestBody USSDRequest request) {
        USSDResponse response = ussdService.getFuelHistory(request);
        return ResponseEntity.ok(ApiResponse.success("Fuel history via USSD", response));
    }

    @PostMapping("/apply-card")
    public ResponseEntity<ApiResponse<USSDResponse>> applyForCard(@RequestBody USSDRequest request) {
        USSDResponse response = ussdService.applyForCard(request);
        return ResponseEntity.ok(ApiResponse.success("Card application via USSD", response));
    }
}