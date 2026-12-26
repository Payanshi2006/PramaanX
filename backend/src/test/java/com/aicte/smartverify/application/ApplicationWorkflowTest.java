package com.aicte.smartverify.application;

import com.aicte.smartverify.application.controller.ApplicationController;
import com.aicte.smartverify.application.dto.ApplicationDecisionRequest;
import com.aicte.smartverify.application.dto.ApplicationResponse;
import com.aicte.smartverify.application.entity.Application;
import com.aicte.smartverify.application.entity.ApplicationStatus;
import com.aicte.smartverify.application.repository.ApplicationRepository;
import com.aicte.smartverify.application.service.ApplicationService;
import com.aicte.smartverify.audit.entity.AuditAction;
import com.aicte.smartverify.audit.service.AuditService;
import com.aicte.smartverify.auth.entity.Role;
import com.aicte.smartverify.auth.entity.RoleName;
import com.aicte.smartverify.auth.entity.User;
import com.aicte.smartverify.auth.repository.UserRepository;
import com.aicte.smartverify.common.exception.GlobalExceptionHandler;
import com.aicte.smartverify.institution.entity.Institution;
import com.aicte.smartverify.institution.repository.InstitutionRepository;
import com.aicte.smartverify.institution.repository.UserInstitutionRepository;
import com.aicte.smartverify.security.OwnershipGuard;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class ApplicationWorkflowTest {

    @Mock
    private ApplicationRepository applicationRepository;

    @Mock
    private InstitutionRepository institutionRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private UserInstitutionRepository userInstitutionRepository;

    @Mock
    private AuditService auditService;

    private ApplicationService applicationService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        OwnershipGuard guard = new OwnershipGuard(userRepository, userInstitutionRepository, applicationRepository);
        applicationService = new ApplicationService(applicationRepository, institutionRepository, guard, auditService);
        mockMvc = MockMvcBuilders
                .standaloneSetup(new ApplicationController(applicationService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void stateMachineEnforcesAllowedAndTerminalTransitions() {
        assertTrue(ApplicationStatus.DRAFT.canTransitionTo(ApplicationStatus.SUBMITTED));
        assertTrue(ApplicationStatus.SUBMITTED.canTransitionTo(ApplicationStatus.UNDER_REVIEW));
        assertTrue(ApplicationStatus.UNDER_REVIEW.canTransitionTo(ApplicationStatus.APPROVED));
        assertTrue(ApplicationStatus.UNDER_REVIEW.canTransitionTo(ApplicationStatus.REJECTED));

        assertFalse(ApplicationStatus.DRAFT.canTransitionTo(ApplicationStatus.APPROVED));
        assertFalse(ApplicationStatus.DRAFT.canTransitionTo(ApplicationStatus.DRAFT));
        assertFalse(ApplicationStatus.SUBMITTED.canTransitionTo(ApplicationStatus.APPROVED));
        assertFalse(ApplicationStatus.APPROVED.canTransitionTo(ApplicationStatus.UNDER_REVIEW));
        assertFalse(ApplicationStatus.REJECTED.canTransitionTo(ApplicationStatus.SUBMITTED));
        assertTrue(ApplicationStatus.APPROVED.isTerminal());
        assertTrue(ApplicationStatus.REJECTED.isTerminal());
        assertFalse(ApplicationStatus.UNDER_REVIEW.isTerminal());
    }

    @Test
    void submitTransitionsDraftToSubmittedAndAuditsEvent() {
        User owner = buildUser(1L, "inst@college.edu.in", RoleName.INSTITUTION);
        Application app = buildApplication(55L, ApplicationStatus.DRAFT, owner);

        when(userRepository.findByEmail("inst@college.edu.in")).thenReturn(Optional.of(owner));
        when(applicationRepository.findById(55L)).thenReturn(Optional.of(app));
        when(applicationRepository.save(any(Application.class))).thenAnswer(inv -> inv.getArgument(0));

        ApplicationResponse response = applicationService.submit(55L, "inst@college.edu.in");

        assertEquals(ApplicationStatus.SUBMITTED, response.getStatus());
        assertNotNull(response.getSubmittedAt());
        verify(auditService).recordApplicationEvent(
                eq(55L),
                eq(owner),
                eq(AuditAction.APPLICATION_STATUS_CHANGED),
                contains("DRAFT to SUBMITTED")
        );
    }

    @Test
    void submitRejectsNonDraftApplication() {
        User owner = buildUser(1L, "inst@college.edu.in", RoleName.INSTITUTION);
        Application app = buildApplication(55L, ApplicationStatus.SUBMITTED, owner);

        when(userRepository.findByEmail("inst@college.edu.in")).thenReturn(Optional.of(owner));
        when(applicationRepository.findById(55L)).thenReturn(Optional.of(app));

        assertThrows(IllegalStateException.class, () -> applicationService.submit(55L, "inst@college.edu.in"));
        verify(auditService, never()).recordApplicationEvent(any(), any(), any(), any());
    }

    @Test
    void decisionBlocksInstitutionUserWithAccessDenied() {
        User instUser = buildUser(1L, "inst@college.edu.in", RoleName.INSTITUTION);
        when(userRepository.findByEmail("inst@college.edu.in")).thenReturn(Optional.of(instUser));

        ApplicationDecisionRequest req = ApplicationDecisionRequest.builder()
                .status(ApplicationStatus.UNDER_REVIEW)
                .build();

        assertThrows(AccessDeniedException.class,
                () -> applicationService.applyDecision(55L, req, "inst@college.edu.in"));
        verify(auditService, never()).recordApplicationEvent(any(), any(), any(), any());
    }

    @Test
    void decisionRejectsSubmittedAsTargetStatus() {
        User officer = buildUser(9L, "officer@aicte.gov.in", RoleName.OFFICER);
        User owner = buildUser(1L, "inst@college.edu.in", RoleName.INSTITUTION);
        Application app = buildApplication(55L, ApplicationStatus.DRAFT, owner);

        when(userRepository.findByEmail("officer@aicte.gov.in")).thenReturn(Optional.of(officer));
        when(applicationRepository.findById(55L)).thenReturn(Optional.of(app));

        ApplicationDecisionRequest req = ApplicationDecisionRequest.builder()
                .status(ApplicationStatus.SUBMITTED)
                .build();

        assertThrows(IllegalArgumentException.class,
                () -> applicationService.applyDecision(55L, req, "officer@aicte.gov.in"));
    }

    @Test
    void decisionAllowsApproveWithCommentAndAuditsEvent() {
        User officer = buildUser(9L, "officer@aicte.gov.in", RoleName.OFFICER);
        User owner = buildUser(1L, "inst@college.edu.in", RoleName.INSTITUTION);
        Application app = buildApplication(55L, ApplicationStatus.UNDER_REVIEW, owner);

        when(userRepository.findByEmail("officer@aicte.gov.in")).thenReturn(Optional.of(officer));
        when(applicationRepository.findById(55L)).thenReturn(Optional.of(app));
        when(applicationRepository.save(any(Application.class))).thenAnswer(inv -> inv.getArgument(0));

        ApplicationDecisionRequest req = ApplicationDecisionRequest.builder()
                .status(ApplicationStatus.APPROVED)
                .comment("All compliance checks reviewed and approved.")
                .build();

        ApplicationResponse response = applicationService.applyDecision(55L, req, "officer@aicte.gov.in");

        assertEquals(ApplicationStatus.APPROVED, response.getStatus());
        assertEquals("All compliance checks reviewed and approved.", response.getReviewComment());
        assertNotNull(response.getReviewedAt());
        verify(auditService).recordApplicationEvent(
                eq(55L),
                eq(officer),
                eq(AuditAction.APPLICATION_STATUS_CHANGED),
                contains("UNDER_REVIEW to APPROVED")
        );
    }

    @Test
    void decisionEndpointReturns400WhenRejectCommentMissing() throws Exception {
        User officer = buildUser(9L, "officer@aicte.gov.in", RoleName.OFFICER);
        User owner = buildUser(1L, "inst@college.edu.in", RoleName.INSTITUTION);
        Application app = buildApplication(55L, ApplicationStatus.UNDER_REVIEW, owner);

        when(userRepository.findByEmail("officer@aicte.gov.in")).thenReturn(Optional.of(officer));
        when(applicationRepository.findById(55L)).thenReturn(Optional.of(app));

        var auth = new UsernamePasswordAuthenticationToken("officer@aicte.gov.in", null, List.of());
        String body = """
                {
                  "status": "REJECTED",
                  "comment": "   "
                }
                """;

        mockMvc.perform(post("/api/applications/55/decision")
                        .principal(auth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void decisionEndpointReturns409OnInvalidTransition() throws Exception {
        User officer = buildUser(9L, "officer@aicte.gov.in", RoleName.OFFICER);
        User owner = buildUser(1L, "inst@college.edu.in", RoleName.INSTITUTION);
        Application app = buildApplication(55L, ApplicationStatus.SUBMITTED, owner);

        when(userRepository.findByEmail("officer@aicte.gov.in")).thenReturn(Optional.of(officer));
        when(applicationRepository.findById(55L)).thenReturn(Optional.of(app));

        var auth = new UsernamePasswordAuthenticationToken("officer@aicte.gov.in", null, List.of());
        String body = """
                {
                  "status": "APPROVED",
                  "comment": "Skipping UNDER_REVIEW"
                }
                """;

        mockMvc.perform(post("/api/applications/55/decision")
                        .principal(auth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.success").value(false));
    }

    private Application buildApplication(Long id, ApplicationStatus status, User creator) {
        Institution institution = Institution.builder()
                .id(10L)
                .name("Test College")
                .aicteCode("1-10")
                .state("Maharashtra")
                .city("Pune")
                .email("info@test.edu.in")
                .active(true)
                .build();
        return Application.builder()
                .id(id)
                .title("EoA 2026-2027")
                .institution(institution)
                .createdBy(creator)
                .academicYear("2026-2027")
                .status(status)
                .build();
    }

    private User buildUser(Long id, String email, RoleName roleName) {
        return User.builder()
                .id(id)
                .fullName("User " + id)
                .email(email)
                .password("hashed")
                .role(Role.builder().id((long) roleName.ordinal() + 1).name(roleName).build())
                .active(true)
                .build();
    }
}
