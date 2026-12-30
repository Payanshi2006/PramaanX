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

    /**
     * Latest verification record per document that is still in one of the given statuses,
     * ordered oldest first to avoid N+1 lookups when building the manual-review queue.
     */
    @Query("""
            select r from VerificationRecord r
            where r.status in :statuses
              and r.id = (
                select max(r2.id) from VerificationRecord r2
                where r2.documentId = r.documentId
                  and r2.createdAt = (
                    select max(r3.createdAt) from VerificationRecord r3
                    where r3.documentId = r.documentId
                  )
              )
            order by r.createdAt asc
            """)
    List<VerificationRecord> findLatestByStatusInOrderByCreatedAtAsc(
            @Param("statuses") Collection<VerificationStatus> statuses);

    long countByApplicationIdAndStatus(Long applicationId, VerificationStatus status);

    boolean existsByDocumentIdAndStatus(Long documentId, VerificationStatus status);

    /** Rows of {status, count} for the application dashboard. */
    @Query("select r.status, count(r) from VerificationRecord r "
            + "where r.applicationId = :applicationId group by r.status")
    List<Object[]> countGroupedByStatus(@Param("applicationId") Long applicationId);
}
