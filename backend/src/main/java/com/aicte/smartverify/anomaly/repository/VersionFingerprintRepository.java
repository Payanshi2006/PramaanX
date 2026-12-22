package com.aicte.smartverify.anomaly.repository;

import com.aicte.smartverify.anomaly.entity.VersionFingerprint;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VersionFingerprintRepository extends JpaRepository<VersionFingerprint, Long> {
    java.util.Optional<VersionFingerprint> findByInstitutionIdAndVersionId(long institutionId, long versionId);

    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    java.util.List<VersionFingerprint> findByInstitutionIdAndDigestAndByteCountOrderByVersionId(
            long institutionId, byte[] digest, long byteCount);
}
