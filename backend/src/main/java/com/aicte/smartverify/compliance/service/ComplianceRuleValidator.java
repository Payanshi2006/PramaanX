package com.aicte.smartverify.compliance.service;

import com.aicte.smartverify.compliance.dto.ComplianceRuleRequest;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Default checks for a compliance rule, applied on create and update before anything is saved.
 *
 * <p>The checks are collected into a list so the caller sees every problem at once,
 * not just the first one. This class holds plain logic only and does not touch the database.
 */
@Component
public class ComplianceRuleValidator {

    public static final int MIN_DESCRIPTION_LENGTH = 10;
    public static final int MAX_DESCRIPTION_LENGTH = 500;

    /** Letters, dash, letters, dash, two or three digits, e.g. EOA-DOC-01. */
    private static final Pattern RULE_CODE = Pattern.compile("^[A-Z]{2,10}-[A-Z]{2,10}-\\d{2,3}$");

    /** Upper-case word used for categories and document types, e.g. EOA or NEW_INSTITUTION. */
    private static final Pattern TOKEN = Pattern.compile("^[A-Z][A-Z0-9_]{1,49}$");

    /** Returns every problem found in the request. An empty list means the request is valid. */
    public List<String> validate(ComplianceRuleRequest request) {
        List<String> errors = new ArrayList<>();
        if (request == null) {
            errors.add("Request body is required");
            return errors;
        }

        checkRuleCode(request, errors);
        checkDescription(request, errors);
        checkCategory(request, errors);
        checkRuleTypeAndDocument(request, errors);
        return errors;
    }

    /** Throws {@link IllegalArgumentException} listing every problem, or returns quietly if valid. */
    public void validateOrThrow(ComplianceRuleRequest request) {
        List<String> errors = validate(request);
        if (!errors.isEmpty()) {
            throw new IllegalArgumentException(String.join("; ", errors));
        }
    }

    /** Trims and upper-cases a rule code. Returns null for null input. */
    public String normalizeCode(String code) {
        if (code == null) {
            return null;
        }
        return code.trim().toUpperCase(Locale.ROOT);
    }

    /**
     * Normalises a category or document type: trims, turns inner spaces into underscores and
     * upper-cases it. Blank input becomes null so "not provided" is always null.
     */
    public String normalizeToken(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        return trimmed.replaceAll("\\s+", "_").toUpperCase(Locale.ROOT);
    }

    private void checkRuleCode(ComplianceRuleRequest request, List<String> errors) {
        String code = normalizeCode(request.getRuleCode());
        if (code == null || code.isEmpty()) {
            errors.add("Rule code is required");
        } else if (!RULE_CODE.matcher(code).matches()) {
            errors.add("Rule code must look like EOA-DOC-01 (letters, dash, letters, dash, 2 or 3 digits)");
        }
    }

    private void checkDescription(ComplianceRuleRequest request, List<String> errors) {
        String description = request.getDescription() == null ? "" : request.getDescription().trim();
        if (description.isEmpty()) {
            errors.add("Description is required");
        } else if (description.length() < MIN_DESCRIPTION_LENGTH) {
            errors.add("Description must be at least " + MIN_DESCRIPTION_LENGTH + " characters");
        } else if (description.length() > MAX_DESCRIPTION_LENGTH) {
            errors.add("Description must be at most " + MAX_DESCRIPTION_LENGTH + " characters");
        }
    }

    private void checkCategory(ComplianceRuleRequest request, List<String> errors) {
        String category = normalizeToken(request.getApplicationCategory());
        if (category == null) {
            errors.add("Application category is required");
        } else if (!TOKEN.matcher(category).matches()) {
            errors.add("Application category must use letters, digits and underscores (for example EOA)");
        }
    }

    private void checkRuleTypeAndDocument(ComplianceRuleRequest request, List<String> errors) {
        String documentType = normalizeToken(request.getRequiredDocumentType());

        if (request.getRuleType() == null) {
            errors.add("Rule type is required");
        } else if (request.getRuleType().requiresDocumentType() && documentType == null) {
            errors.add("A required-document rule must name the document type");
        }

        if (documentType != null && !TOKEN.matcher(documentType).matches()) {
            errors.add("Document type must use letters, digits and underscores (for example NOC)");
        }
    }
}
