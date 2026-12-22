package com.aicte.smartverify.compliance.controller;

import com.aicte.smartverify.common.dto.ApiResponse;
import com.aicte.smartverify.compliance.dto.ComplianceRuleRequest;
import com.aicte.smartverify.compliance.dto.ComplianceRuleResponse;
import com.aicte.smartverify.compliance.entity.RuleType;
import com.aicte.smartverify.compliance.service.ComplianceRuleService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Locale;

/**
 * Manage configurable compliance rules.
 *
 * <p>Admins can create, change and deactivate rules. Admins and officers can read them.
 * All routes already require a valid JWT through {@code SecurityConfig}.
 */
@RestController
@RequestMapping("/api/compliance/rules")
@RequiredArgsConstructor
public class ComplianceRuleController {

    private final ComplianceRuleService ruleService;

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<ComplianceRuleResponse>> create(
            @Valid @RequestBody ComplianceRuleRequest request) {
        ComplianceRuleResponse created = ruleService.create(request);
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.success("Compliance rule created", created));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','OFFICER')")
    public ResponseEntity<ApiResponse<List<ComplianceRuleResponse>>> list(
            @RequestParam(name = "category", required = false) String category,
            @RequestParam(name = "ruleType", required = false) String ruleType,
            @RequestParam(name = "active", required = false) Boolean active) {
        List<ComplianceRuleResponse> rules = ruleService.list(category, parseRuleType(ruleType), active);
        return ResponseEntity.ok(ApiResponse.success(rules));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','OFFICER')")
    public ResponseEntity<ApiResponse<ComplianceRuleResponse>> getById(@PathVariable("id") Long id) {
        return ResponseEntity.ok(ApiResponse.success(ruleService.getById(id)));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<ComplianceRuleResponse>> update(
            @PathVariable("id") Long id,
            @Valid @RequestBody ComplianceRuleRequest request) {
        ComplianceRuleResponse updated = ruleService.update(id, request);
        return ResponseEntity.ok(ApiResponse.success("Compliance rule updated", updated));
    }

    /** Deactivates the rule. Rules are not deleted because compliance results refer to them. */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<ComplianceRuleResponse>> deactivate(@PathVariable("id") Long id) {
        ComplianceRuleResponse deactivated = ruleService.deactivate(id);
        return ResponseEntity.ok(ApiResponse.success("Compliance rule deactivated", deactivated));
    }

    /** Turns the query value into a {@link RuleType}. A wrong value gives 400, not 500. */
    private RuleType parseRuleType(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return RuleType.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException(
                    "Unknown rule type: " + value + ". Use REQUIRED_DOCUMENT, EXPIRY_CHECK or MANUAL_CHECK");
        }
    }
}
