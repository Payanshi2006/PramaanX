package com.aicte.smartverify.compliance.service;

import com.aicte.smartverify.compliance.dto.DocumentSnapshot;
import com.aicte.smartverify.compliance.entity.ComplianceRule;
import com.aicte.smartverify.compliance.entity.ComplianceStatus;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Evaluates {@code REQUIRED_DOCUMENT} compliance rules by checking whether at least one
 * uploaded document matches the rule's {@code requiredDocumentType} (case-insensitive,
 * whitespace normalized to underscores).
 *
 * <p>Missing mandatory documents return {@link ComplianceStatus#NON_COMPLIANT}; missing
 * optional documents return {@link ComplianceStatus#NOT_APPLICABLE}.
 */
@Component
public class RequiredDocumentCheck {

    /**
     * Checks whether the required document type is present in the supplied snapshots.
     *
     * @param rule      compliance rule defining the expected document type and mandatory flag
     * @param documents uploaded document snapshots for the application
     * @return advisory outcome with the matching document ID when present
     */
    public RuleOutcome check(ComplianceRule rule, List<DocumentSnapshot> documents) {
        String type = rule.getRequiredDocumentType();
        return documents.stream()
                .filter(d -> d.isOfType(type))
                .findFirst()
                .map(d -> new RuleOutcome(ComplianceStatus.COMPLIANT,
                        "Required document is uploaded", d.documentId()))
                .orElseGet(() -> rule.isMandatory()
                        ? new RuleOutcome(ComplianceStatus.NON_COMPLIANT,
                                "Missing required document: " + type, null)
                        : new RuleOutcome(ComplianceStatus.NOT_APPLICABLE,
                                "Optional document not uploaded: " + type, null));
    }
}
