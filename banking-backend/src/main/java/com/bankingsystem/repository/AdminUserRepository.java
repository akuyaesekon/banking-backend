package com.bankingsystem.repository;

import com.bankingsystem.model.AdminUser;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface AdminUserRepository extends JpaRepository<AdminUser, Long> {

    // Basic queries
    Optional<AdminUser> findByUsername(String username);
    Optional<AdminUser> findByEmail(String email);

    // Existence checks
    boolean existsByUsername(String username);
    boolean existsByEmail(String email);

    // Role-based queries
    List<AdminUser> findByRole(String role);
    List<AdminUser> findByRoleIn(List<String> roles);

    // Status-based queries
    List<AdminUser> findByIsActiveTrue();
    List<AdminUser> findByIsActiveFalse();

    // Search queries
    @Query("SELECT a FROM AdminUser a WHERE " +
            "LOWER(a.username) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
            "LOWER(a.firstName) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
            "LOWER(a.lastName) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
            "LOWER(a.email) LIKE LOWER(CONCAT('%', :search, '%'))")
    List<AdminUser> searchAdminUsers(@Param("search") String search);

    // Update operations
    @Modifying
    @Query("UPDATE AdminUser a SET a.lastLoginAt = :loginTime WHERE a.id = :id")
    int updateLastLogin(@Param("id") Long id, @Param("loginTime") LocalDateTime loginTime);

    @Modifying
    @Query("UPDATE AdminUser a SET a.passwordHash = :passwordHash, a.passwordChangedAt = :changeTime, a.forcePasswordChange = false WHERE a.id = :id")
    int updatePassword(
            @Param("id") Long id,
            @Param("passwordHash") String passwordHash,
            @Param("changeTime") LocalDateTime changeTime);

    @Modifying
    @Query("UPDATE AdminUser a SET a.isActive = :active WHERE a.id = :id")
    int updateActiveStatus(@Param("id") Long id, @Param("active") boolean active);

    @Modifying
    @Query("UPDATE AdminUser a SET a.forcePasswordChange = :forceChange WHERE a.id = :id")
    int updateForcePasswordChange(@Param("id") Long id, @Param("forceChange") boolean forceChange);

    // Statistics
    @Query("SELECT COUNT(a) FROM AdminUser a")
    long countAllAdminUsers();

    @Query("SELECT a.role, COUNT(a) FROM AdminUser a WHERE a.isActive = true GROUP BY a.role")
    List<Object[]> countActiveAdminsByRole();

    // Find admins who haven't logged in for a while
    @Query("SELECT a FROM AdminUser a WHERE a.lastLoginAt < :cutoffDate AND a.isActive = true")
    List<AdminUser> findInactiveAdmins(@Param("cutoffDate") LocalDateTime cutoffDate);

    // Find admins with expired passwords (90 days)
    @Query("SELECT a FROM AdminUser a WHERE a.passwordChangedAt < :cutoffDate AND a.isActive = true")
    List<AdminUser> findAdminsWithExpiredPasswords(@Param("cutoffDate") LocalDateTime cutoffDate);
}