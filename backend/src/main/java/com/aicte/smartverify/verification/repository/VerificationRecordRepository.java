package com.aicte.smartverify.verification.repository;

import com.aicte.smartverify.verification.entity.VerificationRecord;
import com.aicte.smartverify.verification.entity.VerificationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface VerificationRecordRepository extends JpaRepository<VerificationRecord, Long> {

    /** Full verification history of one document, newest first. */
    List<VerificationRecord> findByDocumentIdOrderByCreatedAtDesc(Long documentId);

    /** Verification history of every document in one application, newest first. */
    List<VerificationRecord> findByApplicationIdOrderByCreatedAtDesc(Long applicationId);

    /** The most recent attempt for a document, i.e. its current verification state. */
    Optional<VerificationRecord> findFirstByDocumentIdOrderByCreatedAtDesc(Long documentId);

    /** Oldest first, so the manual-review queue is worked in order. */
    List<VerificationRecord> findByStatusInOrderByCreatedAtAsc(Collection<VerificationStatus> statuses);

    long countByApplicationIdAndStatus(Long applicationId, VerificationStatus status);

    boolean existsByDocumentIdAndStatus(Long documentId, VerificationStatus status);

    /** Rows of {status, count} for the application dashboard. */
    @Query("select r.status, count(r) from VerificationRecord r "
            + "where r.applicationId = :applicationId group by r.status")
    List<Object[]> countGroupedByStatus(@Param("applicationId") Long applicationId);
}
