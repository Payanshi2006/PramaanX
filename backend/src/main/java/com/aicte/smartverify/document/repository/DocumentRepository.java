package com.aicte.smartverify.document.repository;

import com.aicte.smartverify.document.entity.Document;
import com.aicte.smartverify.document.entity.DocumentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

public interface DocumentRepository extends JpaRepository<Document, Long> {

    List<Document> findByApplicationIdIn(java.util.Collection<Long> applicationIds);

    List<Document> findByApplicationIdOrderByCreatedAtDesc(Long applicationId);

    Optional<Document> findByApplicationIdAndDocumentTypeCode(Long applicationId, String documentTypeCode);

    /** Updates the status only, and only if the file has not been replaced meanwhile. */
    @Transactional
    @Modifying
    @Query("update Document d set d.status = :status, d.updatedAt = CURRENT_TIMESTAMP "
            + "where d.id = :id and d.currentVersion = :version")
    int updateStatus(@Param("id") Long id, @Param("version") Integer version,
                     @Param("status") DocumentStatus status);
}
