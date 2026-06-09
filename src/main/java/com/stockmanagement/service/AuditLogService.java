package com.stockmanagement.service;

import com.stockmanagement.entity.AuditLog;
import com.stockmanagement.repository.AuditLogRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class AuditLogService {

    @Autowired
    private AuditLogRepository auditLogRepository;

    public void log(String action, String details) {
        String username = "SYSTEM";
        Object principal = SecurityContextHolder.getContext().getAuthentication();
        if (principal != null && SecurityContextHolder.getContext().getAuthentication().isAuthenticated()) {
            Object userDetails = SecurityContextHolder.getContext().getAuthentication().getPrincipal();
            if (userDetails instanceof UserDetails) {
                username = ((UserDetails) userDetails).getUsername();
            } else if (userDetails instanceof String) {
                username = (String) userDetails;
            }
        }

        AuditLog log = new AuditLog();
        log.setAction(action);
        log.setDetails(details);
        log.setUsername(username);
        log.setTimestamp(LocalDateTime.now());
        auditLogRepository.save(log);
    }

    public List<AuditLog> getRecentLogs() {
        return auditLogRepository.findFirst10ByOrderByTimestampDesc();
    }
}
