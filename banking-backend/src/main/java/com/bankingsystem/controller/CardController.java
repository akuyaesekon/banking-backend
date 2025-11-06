package com.bankingsystem.controller;

import com.bankingsystem.dto.request.CardApplicationRequest;
import com.bankingsystem.dto.response.ApiResponse;
import com.bankingsystem.dto.response.CardResponse;
import com.bankingsystem.model.Card;
import com.bankingsystem.service.CardService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/cards")
@RequiredArgsConstructor
public class CardController {

    private final CardService cardService;

    @PostMapping("/apply")
    public ResponseEntity<ApiResponse<CardResponse>> applyForCard(
            @Valid @RequestBody CardApplicationRequest request) {
        CardResponse cardResponse = cardService.applyForCard(request);
        return ResponseEntity.ok(ApiResponse.success("Card application submitted successfully", cardResponse));
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<ApiResponse<List<CardResponse>>> getUserCards(@PathVariable Long userId) {
        List<CardResponse> cards = cardService.getUserCards(userId);
        return ResponseEntity.ok(ApiResponse.success("User cards retrieved successfully", cards));
    }

    @GetMapping("/{cardId}")
    public ResponseEntity<ApiResponse<CardResponse>> getCardById(@PathVariable Long cardId) {
        CardResponse card = cardService.getCardById(cardId);
        return ResponseEntity.ok(ApiResponse.success("Card retrieved successfully", card));
    }

    @GetMapping("/number/{cardNumber}")
    public ResponseEntity<ApiResponse<CardResponse>> getCardByNumber(@PathVariable String cardNumber) {
        CardResponse card = cardService.getCardByNumber(cardNumber);
        return ResponseEntity.ok(ApiResponse.success("Card retrieved successfully", card));
    }

    @PutMapping("/{cardId}/activate")
    public ResponseEntity<ApiResponse<String>> activateCard(@PathVariable Long cardId) {
        cardService.activateCard(cardId);
        return ResponseEntity.ok(ApiResponse.success("Card activated successfully", null));
    }

    @PutMapping("/{cardId}/deactivate")
    public ResponseEntity<ApiResponse<String>> deactivateCard(@PathVariable Long cardId) {
        cardService.deactivateCard(cardId);
        return ResponseEntity.ok(ApiResponse.success("Card deactivated successfully", null));
    }

    @PutMapping("/{cardId}/limit")
    public ResponseEntity<ApiResponse<String>> updateCreditLimit(
            @PathVariable Long cardId,
            @RequestParam Double newLimit) {
        cardService.updateCreditLimit(cardId, newLimit);
        return ResponseEntity.ok(ApiResponse.success("Credit limit updated successfully", null));
    }

    @GetMapping("/{cardId}/details")
    public ResponseEntity<ApiResponse<CardResponse>> getCardDetails(@PathVariable Long cardId) {
        CardResponse card = cardService.getCardDetails(cardId);
        return ResponseEntity.ok(ApiResponse.success("Card details retrieved successfully", card));
    }
}