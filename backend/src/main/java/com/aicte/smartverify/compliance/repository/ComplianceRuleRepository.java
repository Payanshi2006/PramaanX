package com.aicte.smartverify.compliance.repository;

import com.aicte.smartverify.compliance.entity.ComplianceRule;
import com.aicte.smartverify.compliance.entity.RuleType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ComplianceRuleRepository extends JpaRepository<ComplianceRule, Long> {

    Optional<ComplianceRule> findByRuleCodeIgnoreCase(String ruleCode);

    boolean existsByRuleCodeIgnoreCase(String ruleCode);

    /** Used on update: the code may be reused by the same rule but not by another one. */
    boolean existsByRuleCodeIgnoreCaseAndIdNot(String ruleCode, Long id);

    /** The checklist the evaluation engine runs for an application category. */
    List<ComplianceRule> findByApplicationCategoryIgnoreCaseAndActiveTrueOrderByRuleCodeAsc(String applicationCategory);

    long countByApplicationCategoryIgnoreCase(String applicationCategory);

    /**
     * Lists rules, narrowing by any filter that is not null. Categories are stored in upper case,
     * so callers pass the category already normalised.
     */
    @Query("""
            select r from ComplianceRule r
            where (:category is null or r.applicationCategory = :category)
              and (:ruleType is null or r.ruleType = :ruleType)
              and (:active is null or r.active = :active)
            order by r.applicationCategory, r.ruleCode
            """)
    List<ComplianceRule> search(@Param("category") String category,
                                @Param("ruleType") RuleType ruleType,
                                @Param("active") Boolean active);
}
