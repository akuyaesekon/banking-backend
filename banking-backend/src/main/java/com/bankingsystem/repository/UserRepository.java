package com.bankingsystem.repository;

import com.bankingsystem.model.User;
import com.bankingsystem.model.enums.KYCStatus;
import com.bankingsystem.model.enums.UserType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    // Basic queries
    Optional<User> findByPhoneNumber(String phoneNumber);
    Optional<User> findByNationalId(String nationalId);
    Optional<User> findByEmail(String email);

    // Existence checks
    boolean existsByPhoneNumber(String phoneNumber);
    boolean existsByNationalId(String nationalId);
    boolean existsByEmail(String email);

    // Status-based queries
    List<User> findByKycStatus(KYCStatus kycStatus);
    Page<User> findByKycStatus(KYCStatus kycStatus, Pageable pageable);

    List<User> findByIsActiveTrue();
    List<User> findByIsActiveFalse();
    List<User> findByIsSuspendedTrue();

    // User type queries
    List<User> findByUserType(UserType userType);
    long countByUserType(UserType userType);

    // KYC status counts
    long countByKycStatus(KYCStatus kycStatus);

    // Search queries
    @Query("SELECT u FROM User u WHERE " +
            "LOWER(u.firstName) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
            "LOWER(u.lastName) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
            "u.phoneNumber LIKE CONCAT('%', :search, '%') OR " +
            "u.nationalId LIKE CONCAT('%', :search, '%')")
    List<User> searchUsers(@Param("search") String search);

    // Date range queries
    List<User> findByCreatedAtBetween(LocalDateTime start, LocalDateTime end);
    List<User> findByLastLoginAtBetween(LocalDateTime start, LocalDateTime end);

    // Complex queries for reporting
    @Query("SELECT u.userType, COUNT(u) FROM User u GROUP BY u.userType")
    List<Object[]> countUsersByType();

    @Query("SELECT u.kycStatus, COUNT(u) FROM User u GROUP BY u.kycStatus")
    List<Object[]> countUsersByKycStatus();

    @Query("SELECT COUNT(u) FROM User u WHERE u.createdAt >= :startDate")
    long countNewUsersSince(@Param("startDate") LocalDateTime startDate);

    // Find users eligible for credit based on KYC and income
    @Query("SELECT u FROM User u WHERE u.kycStatus = 'APPROVED' AND u.monthlyIncome >= :minIncome AND u.isActive = true")
    List<User> findCreditEligibleUsers(@Param("minIncome") Double minIncome);
}