package com.aicte.smartverify.document.repository;

import com.aicte.smartverify.document.entity.DocumentType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DocumentTypeRepository extends JpaRepository<DocumentType, Long> {

    Optional<DocumentType> findByCodeAndActiveTrue(String code);

    List<DocumentType> findAllByActiveTrueOrderByNameAsc();
}
