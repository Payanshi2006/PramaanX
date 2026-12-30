package com.aicte.smartverify.compliance.service;

import com.aicte.smartverify.compliance.entity.RuleType;

import java.util.List;

/** Shared default compliance rules used by both the M4 seeder and the full demo seeder. */
public final class M4DefaultRuleCatalog {

    public record RuleSeed(
            String ruleCode,
            String description,
            String applicationCategory,
            RuleType ruleType,
            String requiredDocumentType,
            boolean mandatory
    ) {}

    public static final List<RuleSeed> EOA_RULES = List.of(
            new RuleSeed("EOA-DOC-01", "Affiliation letter must be uploaded", "EOA",
                    RuleType.REQUIRED_DOCUMENT, "AFFILIATION_LETTER", true),
            new RuleSeed("EOA-DOC-02", "Valid Fire Safety NOC must be uploaded", "EOA",
                    RuleType.REQUIRED_DOCUMENT, "FIRE_NOC", true),
            new RuleSeed("EOA-DOC-03", "Land ownership or lease certificate must be uploaded", "EOA",
                    RuleType.REQUIRED_DOCUMENT, "LAND_CERTIFICATE", true),
            new RuleSeed("EOA-DOC-04", "Building safety certificate must be uploaded", "EOA",
                    RuleType.REQUIRED_DOCUMENT, "BUILDING_SAFETY", true),
            new RuleSeed("EOA-EXP-01", "Fire Safety NOC must not be expired", "EOA",
                    RuleType.EXPIRY_CHECK, "FIRE_NOC", true),
            new RuleSeed("EOA-MAN-01", "Manual faculty qualification spot-check", "EOA",
                    RuleType.MANUAL_CHECK, null, false)
    );

    private M4DefaultRuleCatalog() {}
}
