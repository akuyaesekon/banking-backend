package com.bankingsystem.service;

import com.bankingsystem.dto.request.KYCDocumentRequest;
import com.bankingsystem.exception.KYCValidationException;
import com.bankingsystem.exception.ResourceNotFoundException;
import com.bankingsystem.model.KYCDocument;
import com.bankingsystem.model.User;
import com.bankingsystem.model.enums.KYCStatus;
import com.bankingsystem.repository.KYCDocumentRepository;
import com.bankingsystem.repository.UserRepository;
import com.bankingsystem.util.PhoneVerificationUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class KYCService {

    private final KYCDocumentRepository kycDocumentRepository;
    private final UserRepository userRepository;
    private final PhoneVerificationUtil phoneVerificationUtil;
    private final AuditLogService auditLogService;
    private final BankIntegrationService bankIntegrationService;

    @Transactional
    public void submitKYCDocuments(Long userId, KYCDocumentRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));

        // Validate required documents
        validateKYCDocuments(request);

        // Check if KYC already exists
        Optional<KYCDocument> existingKYC = kycDocumentRepository.findByUser(user);
        if (existingKYC.isPresent()) {
            KYCDocument kyc = existingKYC.get();
            if (kyc.getStatus() == KYCStatus.APPROVED) {
                throw new KYCValidationException("KYC already approved");
            }
            if (kyc.getStatus() == KYCStatus.PENDING || kyc.getStatus() == KYCStatus.UNDER_REVIEW) {
                throw new KYCValidationException("KYC already submitted and under review");
            }
        }

        // Create or update KYC document
        KYCDocument kycDocument = existingKYC.orElse(new KYCDocument());
        kycDocument.setUser(user);
        kycDocument.setNationalIdFront(request.getNationalIdFront());
        kycDocument.setNationalIdBack(request.getNationalIdBack());
        kycDocument.setPassportPhoto(request.getPassportPhoto());
        kycDocument.setProofOfIncome(request.getProofOfIncome());
        kycDocument.setBusinessRegistration(request.getBusinessRegistration());
        kycDocument.setKraPinCertificate(request.getKraPinCertificate());
        kycDocument.setStatus(KYCStatus.PENDING);
        kycDocument.setSubmittedAt(LocalDateTime.now());

        kycDocumentRepository.save(kycDocument);

        // Update user KYC status
        user.setKycStatus(KYCStatus.PENDING);
        userRepository.save(user);

        auditLogService.logAction("KYC_SUBMISSION",
                "KYC documents submitted for user: " + user.getPhoneNumber(),
                user.getPhoneNumber(), null, "KYC", kycDocument.getId(), true);

        log.info("KYC documents submitted for user: {}", user.getPhoneNumber());
    }

    public List<KYCDocument> getUserKYCDocuments(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));

        KYCDocument kycDocument = kycDocumentRepository.findByUser(user)
                .orElseThrow(() -> new ResourceNotFoundException("KYC documents", "user id", userId));

        return List.of(kycDocument);
    }

    public void initiatePhoneVerification(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));

        KYCDocument kycDocument = kycDocumentRepository.findByUser(user)
                .orElseThrow(() -> new ResourceNotFoundException("KYC documents", "user id", userId));

        // Generate verification code using utility
        String verificationCode = phoneVerificationUtil.generateVerificationCode();
        LocalDateTime expiryTime = phoneVerificationUtil.generateExpiryTime();

        kycDocument.setPhoneVerificationCode(verificationCode);
        kycDocument.setPhoneVerificationExpiry(expiryTime);
        kycDocumentRepository.save(kycDocument);

        // TODO: Integrate with actual SMS service
        // For now, just log the verification code
        log.info("Verification code for user {}: {}", user.getPhoneNumber(), verificationCode);

        auditLogService.logAction("PHONE_VERIFICATION_INITIATED",
                "Phone verification initiated for user: " + user.getPhoneNumber(),
                user.getPhoneNumber(), null, "KYC", kycDocument.getId(), true);
    }

    @Transactional
    public void confirmPhoneVerification(Long userId, String verificationCode) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));

        KYCDocument kycDocument = kycDocumentRepository.findByUser(user)
                .orElseThrow(() -> new ResourceNotFoundException("KYC documents", "user id", userId));

        // Validate verification code format
        if (!phoneVerificationUtil.isValidVerificationCode(verificationCode)) {
            throw new KYCValidationException("Invalid verification code format");
        }

        // Check if code matches
        if (!verificationCode.equals(kycDocument.getPhoneVerificationCode())) {
            throw new KYCValidationException("Invalid verification code");
        }

        // Check if code is expired
        if (phoneVerificationUtil.isVerificationCodeExpired(kycDocument.getPhoneVerificationExpiry())) {
            throw new KYCValidationException("Verification code has expired");
        }

        // Mark phone as verified
        kycDocument.setPhoneVerified(true);
        kycDocument.setPhoneVerificationCode(null);
        kycDocument.setPhoneVerificationExpiry(null);
        kycDocumentRepository.save(kycDocument);

        auditLogService.logAction("PHONE_VERIFICATION_CONFIRMED",
                "Phone verified for user: " + user.getPhoneNumber(),
                user.getPhoneNumber(), null, "KYC", kycDocument.getId(), true);
    }

    public KYCStatus getKYCStatus(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));
        return user.getKycStatus();
    }

    @Transactional
    public void approveKYC(Long kycId, String adminUsername) {
        KYCDocument kycDocument = kycDocumentRepository.findById(kycId)
                .orElseThrow(() -> new ResourceNotFoundException("KYC document", "id", kycId));

        if (!kycDocument.isPhoneVerified()) {
            throw new KYCValidationException("Phone must be verified before KYC approval");
        }

        kycDocument.setStatus(KYCStatus.APPROVED);
        kycDocument.setReviewedAt(LocalDateTime.now());
        kycDocument.setReviewedBy(adminUsername);
        kycDocumentRepository.save(kycDocument);

        // Update user KYC status
        User user = kycDocument.getUser();
        user.setKycStatus(KYCStatus.APPROVED);
        userRepository.save(user);

        // Notify bank about KYC approval
        if (bankIntegrationService != null) {
            bankIntegrationService.sendKYCApproval(
                    user.getId().toString(),
                    user.getUserType().toString(),
                    user.getMonthlyIncome() != null ? user.getMonthlyIncome() : 0.0
            );
        }

        auditLogService.logAction("KYC_APPROVED",
                "KYC approved for user: " + user.getPhoneNumber(),
                user.getPhoneNumber(), adminUsername, "KYC", kycDocument.getId(), true);
    }

    @Transactional
    public void rejectKYC(Long kycId, String rejectionReason, String adminUsername) {
        KYCDocument kycDocument = kycDocumentRepository.findById(kycId)
                .orElseThrow(() -> new ResourceNotFoundException("KYC document", "id", kycId));

        kycDocument.setStatus(KYCStatus.REJECTED);
        kycDocument.setRejectionReason(rejectionReason);
        kycDocument.setReviewedAt(LocalDateTime.now());
        kycDocument.setReviewedBy(adminUsername);
        kycDocumentRepository.save(kycDocument);

        // Update user KYC status
        User user = kycDocument.getUser();
        user.setKycStatus(KYCStatus.REJECTED);
        userRepository.save(user);

        auditLogService.logAction("KYC_REJECTED",
                "KYC rejected for user: " + user.getPhoneNumber() + ", Reason: " + rejectionReason,
                user.getPhoneNumber(), adminUsername, "KYC", kycDocument.getId(), true);
    }

    public List<KYCDocument> getPendingKYCDocuments() {
        return kycDocumentRepository.findByStatus(KYCStatus.PENDING);
    }

    public List<KYCDocument> getKYCDocumentsByStatus(KYCStatus status) {
        return kycDocumentRepository.findByStatus(status);
    }

    private void validateKYCDocuments(KYCDocumentRequest request) {
        if (request.getNationalIdFront() == null || request.getNationalIdFront().isEmpty()) {
            throw new KYCValidationException("National ID front image is required");
        }

        if (request.getNationalIdBack() == null || request.getNationalIdBack().isEmpty()) {
            throw new KYCValidationException("National ID back image is required");
        }

        // Additional validation logic can be added here
        if (request.getPassportPhoto() == null || request.getPassportPhoto().isEmpty()) {
            throw new KYCValidationException("Passport photo is required");
        }
    }
}