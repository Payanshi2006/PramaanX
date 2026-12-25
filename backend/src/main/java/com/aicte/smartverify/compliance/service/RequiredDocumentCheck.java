package com.aicte.smartverify.compliance.service;

import com.aicte.smartverify.compliance.dto.DocumentSnapshot;
import com.aicte.smartverify.compliance.entity.ComplianceRule;
import com.aicte.smartverify.compliance.entity.ComplianceStatus;
import org.springframework.stereotype.Component;

import java.util.List;

/** REQUIRED_DOCUMENT rule: is a document of the named type present? */
@Component
public class RequiredDocumentCheck {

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
