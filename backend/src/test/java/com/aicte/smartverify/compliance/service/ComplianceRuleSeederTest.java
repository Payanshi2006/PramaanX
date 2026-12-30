package com.aicte.smartverify.compliance.service;

import com.aicte.smartverify.compliance.entity.ComplianceRule;
import com.aicte.smartverify.compliance.repository.ComplianceRuleRepository;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ComplianceRuleSeederTest {

    @Test
    void seedsDefaultRulesIdempotentlyWithoutDuplicates() {
        ComplianceRuleRepository repo = mock(ComplianceRuleRepository.class);
        Set<String> codes = new HashSet<>();
        when(repo.existsByRuleCodeIgnoreCase(any())).thenAnswer(inv -> codes.contains(inv.getArgument(0)));
        when(repo.save(any(ComplianceRule.class))).thenAnswer(inv -> {
            ComplianceRule r = inv.getArgument(0);
            codes.add(r.getRuleCode());
            return r;
        });

        ComplianceRuleSeeder seeder = new ComplianceRuleSeeder(repo);
        assertEquals(M4DefaultRuleCatalog.EOA_RULES.size(), seeder.seedDefaults());
        assertEquals(0, seeder.seedDefaults());
        assertEquals(M4DefaultRuleCatalog.EOA_RULES.size(), codes.size());
    }
}
