package com.aicte.smartverify.anomaly.repository;

import com.aicte.smartverify.anomaly.entity.DocumentComparison;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DocumentComparisonRepository extends JpaRepository<DocumentComparison, Long> {
    java.util.Optional<DocumentComparison> findByLeftVersionIdAndRightVersionIdAndMethodAndRuleVersion(
            long left, long right, DocumentComparison.Method method, String ruleVersion);
}
