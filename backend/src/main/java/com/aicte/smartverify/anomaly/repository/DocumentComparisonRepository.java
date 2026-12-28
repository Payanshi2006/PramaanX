package com.aicte.smartverify.anomaly.repository;

import com.aicte.smartverify.anomaly.entity.DocumentComparison;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DocumentComparisonRepository extends JpaRepository<DocumentComparison, Long> {
    @org.springframework.data.jpa.repository.Query("""
            select c.ruleVersion from DocumentComparison c
            where c.method = :method and c.leftVersionId in :ids and c.rightVersionId in :ids
            """)
    java.util.Set<String> existingRules(DocumentComparison.Method method, java.util.List<Long> ids);

    java.util.Optional<DocumentComparison> findByLeftVersionIdAndRightVersionIdAndMethodAndRuleVersion(
            long left, long right, DocumentComparison.Method method, String ruleVersion);
}
