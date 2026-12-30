package com.aicte.smartverify.compliance.service;

import com.aicte.smartverify.compliance.dto.DocumentSnapshot;
import com.aicte.smartverify.compliance.entity.ComplianceRule;
import com.aicte.smartverify.compliance.entity.ComplianceStatus;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Evaluates {@code EXPIRY_CHECK} compliance rules using {@code Asia/Kolkata} calendar dates.
 *
 * <p>A document remains valid through its expiry date inclusive. Documents expiring within
 * {@link #DEFAULT_WARNING_DAYS} days remain {@link ComplianceStatus#COMPLIANT} with a
 * {@code WARNING:} reason so reviewers see upcoming renewals early.
 */
@Component
public class ExpiryDateChecker {

    public static final int DEFAULT_WARNING_DAYS = 30;

    private final Clock clock;
    private final int warningDays;

    public ExpiryDateChecker() {
        this(Clock.system(ZoneId.of("Asia/Kolkata")), DEFAULT_WARNING_DAYS);
    }

    ExpiryDateChecker(Clock clock) {
        this(clock, DEFAULT_WARNING_DAYS);
    }

    ExpiryDateChecker(Clock clock, int warningDays) {
        this.clock = clock;
        this.warningDays = Math.max(0, warningDays);
    }

    public RuleOutcome check(ComplianceRule rule, List<DocumentSnapshot> documents) {
        List<DocumentSnapshot> relevant = (documents == null ? List.<DocumentSnapshot>of() : documents).stream()
                .filter(java.util.Objects::nonNull)
                .filter(d -> d.isOfType(rule.getRequiredDocumentType()))
                .toList();
        if (relevant.isEmpty()) {
            return new RuleOutcome(ComplianceStatus.NOT_APPLICABLE, "No document to check for expiry", null);
        }
        LocalDate today = LocalDate.now(clock);
        for (DocumentSnapshot d : relevant) {
            if (d.expiryDate() != null && d.expiryDate().isBefore(today)) {
                ComplianceStatus status = rule.isMandatory()
                        ? ComplianceStatus.NON_COMPLIANT
                        : ComplianceStatus.MANUAL_REVIEW_REQUIRED;
                return new RuleOutcome(status,
                        d.documentType() + " expired on " + d.expiryDate(), d.documentId());
            }
        }
        for (DocumentSnapshot d : relevant) {
            if (d.expiryExpected() && d.expiryDate() == null) {
                return new RuleOutcome(ComplianceStatus.MANUAL_REVIEW_REQUIRED,
                        "Expiry date could not be read for " + d.documentType(), d.documentId());
            }
        }
        LocalDate warningCutoff = today.plusDays(warningDays);
        Optional<DocumentSnapshot> expiringSoon = relevant.stream()
                .filter(d -> d.expiryDate() != null && !d.expiryDate().isAfter(warningCutoff))
                .min(Comparator.comparing(DocumentSnapshot::expiryDate));
        if (expiringSoon.isPresent()) {
            DocumentSnapshot d = expiringSoon.get();
            long daysLeft = ChronoUnit.DAYS.between(today, d.expiryDate());
            String message = daysLeft == 0
                    ? "WARNING: " + d.documentType() + " expires today (" + d.expiryDate() + ")"
                    : "WARNING: " + d.documentType() + " expires soon on " + d.expiryDate()
                            + " (" + daysLeft + (daysLeft == 1 ? " day" : " days") + " remaining)";
            return new RuleOutcome(ComplianceStatus.COMPLIANT, message, d.documentId());
        }
        return new RuleOutcome(ComplianceStatus.COMPLIANT, "No expired documents found",
                relevant.get(0).documentId());
    }
}
