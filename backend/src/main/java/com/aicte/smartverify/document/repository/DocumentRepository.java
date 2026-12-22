package com.aicte.smartverify.document.repository;

import com.aicte.smartverify.document.entity.Document;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DocumentRepository extends JpaRepository<Document, Long> {

    List<Document> findByApplicationIdOrderByCreatedAtDesc(Long applicationId);

    Optional<Document> findByApplicationIdAndDocumentTypeCode(Long applicationId, String documentTypeCode);
}
