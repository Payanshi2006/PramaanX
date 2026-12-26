package com.aicte.smartverify.audit.repository;

import com.aicte.smartverify.audit.entity.AuthAuditLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AuthAuditLogRepository extends JpaRepository<AuthAuditLog, Long> {

    List<AuthAuditLog> findByUserIdOrderByCreatedAtDesc(Long userId);

    List<AuthAuditLog> findByEmailOrderByCreatedAtDesc(String email);
}
