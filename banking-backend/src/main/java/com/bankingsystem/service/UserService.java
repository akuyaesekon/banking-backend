package com.bankingsystem.service;

import com.bankingsystem.dto.request.UserRegistrationRequest;
import com.bankingsystem.dto.response.UserResponse;
import com.bankingsystem.model.User;
import com.bankingsystem.model.Wallet;
import com.bankingsystem.model.CreditLedger;
import com.bankingsystem.model.enums.KYCStatus;
import com.bankingsystem.model.enums.UserType;
import com.bankingsystem.repository.UserRepository;
import com.bankingsystem.repository.WalletRepository;
import com.bankingsystem.repository.CreditLedgerRepository;
import com.bankingsystem.util.CreditRulesEngine;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserService {

    private final UserRepository userRepository;
    private final WalletRepository walletRepository;
    private final CreditLedgerRepository creditLedgerRepository;
    private final PasswordEncoder passwordEncoder;
    private final CreditRulesEngine creditRulesEngine;
    private final AuditLogService auditLogService;

    @Transactional
    public UserResponse registerUser(UserRegistrationRequest request) {
        log.info("Registering new user with phone: {}", request.getPhoneNumber());

        // Validate unique constraints
        if (userRepository.existsByPhoneNumber(request.getPhoneNumber())) {
            throw new RuntimeException("Phone number already registered");
        }
        if (userRepository.existsByNationalId(request.getNationalId())) {
            throw new RuntimeException("National ID already registered");
        }

        // Create user
        User user = new User();
        user.setPhoneNumber(request.getPhoneNumber());
        user.setNationalId(request.getNationalId());
        user.setFirstName(request.getFirstName());
        user.setLastName(request.getLastName());
        user.setEmail(request.getEmail());
        user.setUserType(request.getUserType());
        user.setMonthlyIncome(request.getMonthlyIncome());
        user.setPinHash(passwordEncoder.encode(request.getPin()));
        user.setKycStatus(KYCStatus.PENDING);

        User savedUser = userRepository.save(user);

        // Create wallet for user
        Wallet wallet = new Wallet();
        wallet.setUser(savedUser);
        walletRepository.save(wallet);

        // Create credit ledger for user
        CreditLedger creditLedger = new CreditLedger();
        creditLedger.setUser(savedUser);

        // Set initial credit limit based on user type and income
        double creditLimit = creditRulesEngine.calculateCreditLimit(
                request.getUserType(),
                request.getMonthlyIncome() != null ? request.getMonthlyIncome() : 0.0
        );
        creditLedger.setCreditLimit(BigDecimal.valueOf(creditLimit));
        creditLedger.setAvailableCredit(BigDecimal.valueOf(creditLimit));
        creditLedgerRepository.save(creditLedger);

        auditLogService.logAction("USER_REGISTRATION",
                "User registered successfully: " + savedUser.getPhoneNumber(),
                savedUser.getPhoneNumber(), null, "USER", savedUser.getId(), true);

        return mapToUserResponse(savedUser);
    }

    public UserResponse getUserById(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found with id: " + userId));
        return mapToUserResponse(user);
    }

    public UserResponse getUserByPhoneNumber(String phoneNumber) {
        User user = userRepository.findByPhoneNumber(phoneNumber)
                .orElseThrow(() -> new RuntimeException("User not found with phone: " + phoneNumber));
        return mapToUserResponse(user);
    }

    public List<UserResponse> getAllUsers() {
        return userRepository.findAll().stream()
                .map(this::mapToUserResponse)
                .collect(Collectors.toList());
    }

    public UserResponse updateUserProfile(Long userId, UserRegistrationRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        user.setFirstName(request.getFirstName());
        user.setLastName(request.getLastName());
        user.setEmail(request.getEmail());
        user.setMonthlyIncome(request.getMonthlyIncome());

        User updatedUser = userRepository.save(user);

        auditLogService.logAction("USER_PROFILE_UPDATE",
                "User profile updated: " + updatedUser.getPhoneNumber(),
                updatedUser.getPhoneNumber(), null, "USER", updatedUser.getId(), true);

        return mapToUserResponse(updatedUser);
    }

    public String getUserStatus(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        StringBuilder status = new StringBuilder();
        status.append("KYC Status: ").append(user.getKycStatus().getDescription());
        status.append(" | Active: ").append(user.isActive());
        status.append(" | Suspended: ").append(user.isSuspended());

        return status.toString();
    }

    public void deactivateUser(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));
        user.setActive(false);
        userRepository.save(user);

        auditLogService.logAction("USER_DEACTIVATION",
                "User deactivated: " + user.getPhoneNumber(),
                user.getPhoneNumber(), null, "USER", user.getId(), true);
    }

    public void suspendUser(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));
        user.setSuspended(true);
        userRepository.save(user);

        auditLogService.logAction("USER_SUSPENSION",
                "User suspended: " + user.getPhoneNumber(),
                user.getPhoneNumber(), null, "USER", user.getId(), true);
    }

    public void unsuspendUser(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));
        user.setSuspended(false);
        userRepository.save(user);

        auditLogService.logAction("USER_UNSUSPENSION",
                "User unsuspended: " + user.getPhoneNumber(),
                user.getPhoneNumber(), null, "USER", user.getId(), true);
    }

    private UserResponse mapToUserResponse(User user) {
        UserResponse response = new UserResponse();
        response.setId(user.getId());
        response.setPhoneNumber(user.getPhoneNumber());
        response.setNationalId(user.getNationalId());
        response.setFirstName(user.getFirstName());
        response.setLastName(user.getLastName());
        response.setEmail(user.getEmail());
        response.setUserType(user.getUserType());
        response.setKycStatus(user.getKycStatus());
        response.setMonthlyIncome(user.getMonthlyIncome());
        response.setActive(user.isActive());
        response.setCreatedAt(user.getCreatedAt());
        response.setUpdatedAt(user.getUpdatedAt());

        // Load additional data
        Wallet wallet = walletRepository.findByUser(user).orElse(null);
        if (wallet != null) {
            // Map wallet data if needed
        }

        return response;
    }
}