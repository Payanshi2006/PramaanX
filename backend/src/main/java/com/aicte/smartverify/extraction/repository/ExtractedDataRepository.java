package com.aicte.smartverify.extraction.repository;

import com.aicte.smartverify.extraction.entity.ExtractedData;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ExtractedDataRepository extends JpaRepository<ExtractedData, Long> {

    Optional<ExtractedData> findFirstByDocumentIdAndDocumentVersionIdOrderByCreatedAtDescIdDesc(
            Long documentId, Long documentVersionId);

    Optional<ExtractedData> findFirstByDocumentIdOrderByCreatedAtDescIdDesc(Long documentId);
}
