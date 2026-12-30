package com.aicte.smartverify.compliance.service;

import com.aicte.smartverify.compliance.entity.ComplianceRule;
import com.aicte.smartverify.compliance.repository.ComplianceRuleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Opt-in, idempotent seeder for default EOA compliance rules.
 * Enable with {@code app.seed.m4-defaults=true} ({@code APP_SEED_M4_DEFAULTS=true}).
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "app.seed.m4-defaults", havingValue = "true")
@RequiredArgsConstructor
public class ComplianceRuleSeeder implements ApplicationRunner {

    private final ComplianceRuleRepository ruleRepository;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        int created = seedDefaults();
        log.info("M4 compliance rule seeding complete ({} new rules added).", created);
    }

    public int seedDefaults() {
        int created = 0;
        for (M4DefaultRuleCatalog.RuleSeed seed : M4DefaultRuleCatalog.EOA_RULES) {
            if (!ruleRepository.existsByRuleCodeIgnoreCase(seed.ruleCode())) {
                ruleRepository.save(ComplianceRule.builder()
                        .ruleCode(seed.ruleCode())
                        .description(seed.description())
                        .applicationCategory(seed.applicationCategory())
                        .ruleType(seed.ruleType())
                        .requiredDocumentType(seed.requiredDocumentType())
                        .mandatory(seed.mandatory())
                        .active(true)
                        .build());
                created++;
            }
        }
        return created;
    }
}
