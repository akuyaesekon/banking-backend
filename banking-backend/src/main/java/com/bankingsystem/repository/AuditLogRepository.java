package com.bankingsystem.repository;

import com.bankingsystem.model.AuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {

    // Basic queries
    List<AuditLog> findByAction(String action);
    List<AuditLog> findByAdminUser(String adminUser);
    List<AuditLog> findByUserPhone(String userPhone);
    List<AuditLog> findByResourceType(String resourceType);
    List<AuditLog> findByResourceId(Long resourceId);

    // Status-based queries
    List<AuditLog> findBySuccessTrue();
    List<AuditLog> findBySuccessFalse();

    // Date range queries
    List<AuditLog> findByTimestampBetween(LocalDateTime start, LocalDateTime end);
    List<AuditLog> findByTimestampAfter(LocalDateTime date);
    List<AuditLog> findByTimestampBefore(LocalDateTime date);

    // Paginated queries
    Page<AuditLog> findByAction(String action, Pageable pageable);
    Page<AuditLog> findByAdminUser(String adminUser, Pageable pageable);
    Page<AuditLog> findByUserPhone(String userPhone, Pageable pageable);
    Page<AuditLog> findByTimestampBetween(LocalDateTime start, LocalDateTime end, Pageable pageable);

    // Complex search queries
    @Query("SELECT a FROM AuditLog a WHERE " +
            "(:action IS NULL OR a.action = :action) AND " +
            "(:adminUser IS NULL OR a.adminUser = :adminUser) AND " +
            "(:userPhone IS NULL OR a.userPhone = :userPhone) AND " +
            "(:success IS NULL OR a.success = :success) AND " +
            "a.timestamp BETWEEN :startDate AND :endDate")
    List<AuditLog> findWithFilters(
            @Param("action") String action,
            @Param("adminUser") String adminUser,
            @Param("userPhone") String userPhone,
            @Param("success") Boolean success,
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate);

    // Statistics and reporting
    @Query("SELECT COUNT(a) FROM AuditLog a WHERE a.timestamp BETWEEN :start AND :end")
    long countLogsInPeriod(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    @Query("SELECT a.action, COUNT(a) FROM AuditLog a WHERE a.timestamp BETWEEN :start AND :end GROUP BY a.action ORDER BY COUNT(a) DESC")
    List<Object[]> getActionCounts(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    @Query("SELECT a.adminUser, COUNT(a) FROM AuditLog a WHERE a.timestamp BETWEEN :start AND :end AND a.adminUser IS NOT NULL GROUP BY a.adminUser ORDER BY COUNT(a) DESC")
    List<Object[]> getAdminActivityCounts(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    @Query("SELECT a.resourceType, COUNT(a) FROM AuditLog a WHERE a.timestamp BETWEEN :start AND :end GROUP BY a.resourceType")
    List<Object[]> getResourceTypeCounts(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    // Error analysis
    @Query("SELECT a.action, COUNT(a) FROM AuditLog a WHERE a.success = false AND a.timestamp BETWEEN :start AND :end GROUP BY a.action")
    List<Object[]> getFailedActionCounts(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    // Find recent activities for a user
    @Query("SELECT a FROM AuditLog a WHERE a.userPhone = :userPhone ORDER BY a.timestamp DESC LIMIT :limit")
    List<AuditLog> findRecentUserActivities(@Param("userPhone") String userPhone, @Param("limit") int limit);

    // Cleanup old logs (for scheduled tasks)
    @Query("DELETE FROM AuditLog a WHERE a.timestamp < :cutoffDate")
    int deleteLogsOlderThan(@Param("cutoffDate") LocalDateTime cutoffDate);
}