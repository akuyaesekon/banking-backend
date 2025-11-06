package com.bankingsystem.repository;

import com.bankingsystem.model.KYCDocument;
import com.bankingsystem.model.User;
import com.bankingsystem.model.enums.KYCStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface KYCDocumentRepository extends JpaRepository<KYCDocument, Long> {

    // Basic queries
    Optional<KYCDocument> findByUser(User user);
    Optional<KYCDocument> findByUserId(Long userId);

    // Status-based queries
    List<KYCDocument> findByStatus(KYCStatus status);
    List<KYCDocument> findByStatusIn(List<KYCStatus> statuses);

    // Date range queries
    List<KYCDocument> findBySubmittedAtBetween(LocalDateTime start, LocalDateTime end);
    List<KYCDocument> findByReviewedAtBetween(LocalDateTime start, LocalDateTime end);

    // Admin review queries
    List<KYCDocument> findByReviewedBy(String adminUsername);

    // Phone verification queries
    List<KYCDocument> findByPhoneVerifiedTrue();
    List<KYCDocument> findByPhoneVerifiedFalse();

    @Query("SELECT k FROM KYCDocument k WHERE k.phoneVerificationCode = :code AND k.phoneVerificationExpiry > :now")
    Optional<KYCDocument> findValidPhoneVerification(@Param("code") String code, @Param("now") LocalDateTime now);

    // Update operations
    @Modifying
    @Query("UPDATE KYCDocument k SET k.status = :status, k.reviewedAt = :reviewedAt, k.reviewedBy = :reviewedBy, k.rejectionReason = :rejectionReason WHERE k.id = :id")
    int updateKYCStatus(
            @Param("id") Long id,
            @Param("status") KYCStatus status,
            @Param("reviewedAt") LocalDateTime reviewedAt,
            @Param("reviewedBy") String reviewedBy,
            @Param("rejectionReason") String rejectionReason);

    @Modifying
    @Query("UPDATE KYCDocument k SET k.phoneVerified = true, k.phoneVerificationCode = null, k.phoneVerificationExpiry = null WHERE k.user.id = :userId")
    int markPhoneAsVerified(@Param("userId") Long userId);

    @Modifying
    @Query("UPDATE KYCDocument k SET k.phoneVerificationCode = :code, k.phoneVerificationExpiry = :expiry WHERE k.user.id = :userId")
    int updatePhoneVerificationCode(
            @Param("userId") Long userId,
            @Param("code") String code,
            @Param("expiry") LocalDateTime expiry);

    // Statistics
    @Query("SELECT COUNT(k) FROM KYCDocument k WHERE k.status = :status")
    long countByStatus(@Param("status") KYCStatus status);

    @Query("SELECT k.status, COUNT(k) FROM KYCDocument k GROUP BY k.status")
    List<Object[]> countByStatusGroup();

    // Find KYC documents pending review for more than X days
    @Query("SELECT k FROM KYCDocument k WHERE k.status = 'PENDING' AND k.submittedAt < :cutoffDate")
    List<KYCDocument> findPendingKYCOlderThan(@Param("cutoffDate") LocalDateTime cutoffDate);

    // Find approved KYC documents expiring soon
    @Query("SELECT k FROM KYCDocument k WHERE k.status = 'APPROVED' AND k.reviewedAt < :expiryCutoff")
    List<KYCDocument> findApprovedKYCExpiringSoon(@Param("expiryCutoff") LocalDateTime expiryCutoff);
}