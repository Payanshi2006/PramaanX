package com.aicte.smartverify.audit.repository;

import com.aicte.smartverify.audit.entity.AuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {
    Page<AuditLog> findByApplicationIdOrderByCreatedAtDescIdDesc(Long applicationId, Pageable pageable);
}
