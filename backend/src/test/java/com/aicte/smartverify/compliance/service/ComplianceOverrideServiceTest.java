package com.aicte.smartverify.compliance.service;

import com.aicte.smartverify.activity.service.WorkspaceAccess;
import com.aicte.smartverify.audit.entity.AuditAction;
import com.aicte.smartverify.audit.service.AuditService;
import com.aicte.smartverify.auth.entity.User;
import com.aicte.smartverify.common.exception.ResourceNotFoundException;
import com.aicte.smartverify.compliance.dto.ComplianceReportResponse;
import com.aicte.smartverify.compliance.dto.OverrideRequest;
import com.aicte.smartverify.compliance.entity.ComplianceResult;
import com.aicte.smartverify.compliance.entity.ComplianceRule;
import com.aicte.smartverify.compliance.entity.ComplianceStatus;
import com.aicte.smartverify.compliance.repository.ComplianceResultRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.Authentication;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ComplianceOverrideServiceTest {

    @Mock private ComplianceResultRepository resultRepository;
    @Mock private WorkspaceAccess access;
    @Mock private AuditService auditService;

    @InjectMocks
    private ComplianceOverrideService service;

    private User reviewer() {
        return User.builder().id(9L).fullName("Officer One").email("officer@aicte.test").build();
    }

    private ComplianceResult result(long id, long appId, ComplianceStatus status, boolean overridden) {
        ComplianceRule rule = ComplianceRule.builder().id(3L).ruleCode("EOA-MAN-01").description("Manual check").build();
        return ComplianceResult.builder()
                .id(id).applicationId(appId).rule(rule).status(status)
                .reason("Needs review").overridden(overridden).build();
    }

    @Test
    void validOverrideUpdatesResultAndLogsAudit() {
        Authentication auth = mock(Authentication.class);
        User user = reviewer();
        ComplianceResult row = result(5L, 10L, ComplianceStatus.MANUAL_REVIEW_REQUIRED, false);
        when(access.currentUser(auth)).thenReturn(user);
        when(resultRepository.findById(5L)).thenReturn(Optional.of(row));
        when(resultRepository.save(any(ComplianceResult.class))).thenAnswer(inv -> inv.getArgument(0));

        ComplianceReportResponse.Item updated = service.override(
                10L, 5L,
                new OverrideRequest(ComplianceStatus.COMPLIANT, "  Verified manually with university registrar  "),
                auth);

        assertThat(updated.status()).isEqualTo(ComplianceStatus.COMPLIANT);
        assertThat(updated.overridden()).isTrue();
        assertThat(updated.overriddenBy()).isEqualTo(9L);
        assertThat(updated.overrideComment()).isEqualTo("Verified manually with university registrar");
        assertThat(updated.overriddenAt()).isNotNull();
        verify(auditService).log(eq(10L), eq(AuditAction.COMPLIANCE_OVERRIDDEN),
                contains("EOA-MAN-01"), eq(auth));
    }

    @Test
    void previouslyOverriddenItemCanBeRevised() {
        Authentication auth = mock(Authentication.class);
        User user = reviewer();
        ComplianceResult row = result(5L, 10L, ComplianceStatus.COMPLIANT, true);
        when(access.currentUser(auth)).thenReturn(user);
        when(resultRepository.findById(5L)).thenReturn(Optional.of(row));
        when(resultRepository.save(any(ComplianceResult.class))).thenAnswer(inv -> inv.getArgument(0));

        ComplianceReportResponse.Item updated = service.override(
                10L, 5L,
                new OverrideRequest(ComplianceStatus.NON_COMPLIANT, "Follow-up check found missing seal"),
                auth);

        assertThat(updated.status()).isEqualTo(ComplianceStatus.NON_COMPLIANT);
        verify(auditService).log(eq(10L), eq(AuditAction.COMPLIANCE_OVERRIDDEN),
                contains("COMPLIANT to NON_COMPLIANT"), eq(auth));
    }

    @Test
    void blankOrShortCommentIsRejected() {
        Authentication auth = mock(Authentication.class);
        assertThatThrownBy(() -> service.override(10L, 5L,
                new OverrideRequest(ComplianceStatus.COMPLIANT, "   "), auth))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("required");
        assertThatThrownBy(() -> service.override(10L, 5L,
                new OverrideRequest(ComplianceStatus.COMPLIANT, "too short"), auth))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("between 10 and 500");
        verifyNoInteractions(resultRepository, auditService);
    }

    @Test
    void pendingTargetStatusIsRejected() {
        Authentication auth = mock(Authentication.class);
        assertThatThrownBy(() -> service.override(10L, 5L,
                new OverrideRequest(ComplianceStatus.PENDING, "Valid long justification comment"), auth))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("PENDING");
        verifyNoInteractions(resultRepository, auditService);
    }

    @Test
    void nonManualReviewItemCannotBeOverridden() {
        Authentication auth = mock(Authentication.class);
        User user = reviewer();
        when(access.currentUser(auth)).thenReturn(user);
        when(resultRepository.findById(5L))
                .thenReturn(Optional.of(result(5L, 10L, ComplianceStatus.COMPLIANT, false)));

        assertThatThrownBy(() -> service.override(10L, 5L,
                new OverrideRequest(ComplianceStatus.NON_COMPLIANT, "Valid long justification comment"), auth))
                .isInstanceOf(IllegalStateException.class);
        verifyNoInteractions(auditService);
    }

    @Test
    void resultFromDifferentApplicationReturnsNotFound() {
        Authentication auth = mock(Authentication.class);
        User user = reviewer();
        when(access.currentUser(auth)).thenReturn(user);
        when(resultRepository.findById(5L))
                .thenReturn(Optional.of(result(5L, 99L, ComplianceStatus.MANUAL_REVIEW_REQUIRED, false)));

        assertThatThrownBy(() -> service.override(10L, 5L,
                new OverrideRequest(ComplianceStatus.COMPLIANT, "Valid long justification comment"), auth))
                .isInstanceOf(ResourceNotFoundException.class);
        verifyNoInteractions(auditService);
    }
}
