package com.aicte.smartverify.verification.repository;

import com.aicte.smartverify.verification.entity.VerificationMethod;
import com.aicte.smartverify.verification.entity.VerificationSource;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface VerificationSourceRepository extends JpaRepository<VerificationSource, Long> {

    Optional<VerificationSource> findByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCase(String name);

    /** All active sources, alphabetical, for the source registry screen. */
    List<VerificationSource> findByActiveTrueOrderByNameAsc();

    /** Active sources that use one verification method, e.g. all QR sources. */
    List<VerificationSource> findBySourceTypeAndActiveTrue(VerificationMethod sourceType);

    /** Looks up the active source registered for a host read from a QR code URL. */
    Optional<VerificationSource> findFirstByAllowedDomainIgnoreCaseAndActiveTrue(String allowedDomain);

    long countByActiveTrue();
}
