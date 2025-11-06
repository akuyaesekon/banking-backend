package com.bankingsystem.service;

import com.bankingsystem.model.AuditLog;
import com.bankingsystem.repository.AuditLogRepository;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuditLogService {

    private final AuditLogRepository auditLogRepository;
    private final HttpServletRequest httpServletRequest;

    public void logAction(String action, String description, String userPhone,
                          String adminUser, String resourceType, Long resourceId,
                          boolean success) {
        try {
            AuditLog auditLog = new AuditLog();
            auditLog.setAction(action);
            auditLog.setDescription(description);
            auditLog.setUserPhone(userPhone);
            auditLog.setAdminUser(adminUser);
            auditLog.setResourceType(resourceType);
            auditLog.setResourceId(resourceId);
            auditLog.setSuccess(success);
            auditLog.setTimestamp(LocalDateTime.now());
            auditLog.setIpAddress(getClientIpAddress());
            auditLog.setUserAgent(getUserAgent());

            auditLogRepository.save(auditLog);

        } catch (Exception e) {
            log.error("Failed to save audit log: {}", e.getMessage());
            // Don't throw exception to avoid disrupting main business logic
        }
    }

    public void logAction(String action, String description, String userPhone,
                          boolean success) {
        logAction(action, description, userPhone, null, "SYSTEM", null, success);
    }

    public void logError(String action, String errorMessage, String userPhone,
                         String resourceType, Long resourceId) {
        logAction(action, errorMessage, userPhone, null, resourceType, resourceId, false);
    }

    private String getClientIpAddress() {
        String xForwardedFor = httpServletRequest.getHeader("X-Forwarded-For");
        if (xForwardedFor != null && !xForwardedFor.isEmpty()) {
            return xForwardedFor.split(",")[0].trim();
        }
        return httpServletRequest.getRemoteAddr();
    }

    private String getUserAgent() {
        return httpServletRequest.getHeader("User-Agent");
    }
}