package com.aicte.smartverify.security;

import com.aicte.smartverify.application.controller.ApplicationController;
import com.aicte.smartverify.application.entity.Application;
import com.aicte.smartverify.application.entity.ApplicationStatus;
import com.aicte.smartverify.application.repository.ApplicationRepository;
import com.aicte.smartverify.application.service.ApplicationService;
import com.aicte.smartverify.audit.service.AuditService;
import com.aicte.smartverify.auth.entity.Role;
import com.aicte.smartverify.auth.entity.RoleName;
import com.aicte.smartverify.auth.entity.User;
import com.aicte.smartverify.auth.repository.UserRepository;
import com.aicte.smartverify.common.exception.GlobalExceptionHandler;
import com.aicte.smartverify.institution.entity.Institution;
import com.aicte.smartverify.institution.repository.InstitutionRepository;
import com.aicte.smartverify.institution.repository.UserInstitutionRepository;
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

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class ForbiddenAccessTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private UserInstitutionRepository userInstitutionRepository;

    @Mock
    private ApplicationRepository applicationRepository;

    @Mock
    private InstitutionRepository institutionRepository;

    @Mock
    private AuditService auditService;

    @Test
    void ownershipGuardBlocksInstitutionUserFromOtherInstitution() {
        User instUser = buildUser(1L, "inst-a@college.edu.in", RoleName.INSTITUTION);
        when(userRepository.findByEmail("inst-a@college.edu.in")).thenReturn(Optional.of(instUser));
        when(userInstitutionRepository.existsByUserIdAndInstitutionId(1L, 200L)).thenReturn(false);

        OwnershipGuard guard = new OwnershipGuard(userRepository, userInstitutionRepository, applicationRepository);

        assertThrows(AccessDeniedException.class,
                () -> guard.requireInstitutionAccess("inst-a@college.edu.in", 200L));
    }

    @Test
    void ownershipGuardBlocksInstitutionUserFromOtherInstitutionsApplication() {
        User instUser = buildUser(1L, "inst-a@college.edu.in", RoleName.INSTITUTION);
        User otherUser = buildUser(2L, "inst-b@college.edu.in", RoleName.INSTITUTION);
        Institution otherInst = buildInstitution(200L, "Other College");
        Application otherApp = Application.builder()
                .id(55L)
                .title("EoA 2026-2027")
                .institution(otherInst)
                .createdBy(otherUser)
                .academicYear("2026-2027")
                .status(ApplicationStatus.DRAFT)
                .build();

        when(userRepository.findByEmail("inst-a@college.edu.in")).thenReturn(Optional.of(instUser));
        when(applicationRepository.findById(55L)).thenReturn(Optional.of(otherApp));
        when(userInstitutionRepository.existsByUserIdAndInstitutionId(1L, 200L)).thenReturn(false);

        OwnershipGuard guard = new OwnershipGuard(userRepository, userInstitutionRepository, applicationRepository);

        assertThrows(AccessDeniedException.class,
                () -> guard.requireApplicationAccess("inst-a@college.edu.in", 55L));
    }

    @Test
    void ownershipGuardAllowsOfficerAccessToAnyApplication() {
        User officer = buildUser(9L, "officer@aicte.gov.in", RoleName.OFFICER);
        User otherUser = buildUser(2L, "inst-b@college.edu.in", RoleName.INSTITUTION);
        Institution otherInst = buildInstitution(200L, "Other College");
        Application otherApp = Application.builder()
                .id(55L)
                .institution(otherInst)
                .createdBy(otherUser)
                .status(ApplicationStatus.SUBMITTED)
                .build();

        when(userRepository.findByEmail("officer@aicte.gov.in")).thenReturn(Optional.of(officer));
        when(applicationRepository.findById(55L)).thenReturn(Optional.of(otherApp));

        OwnershipGuard guard = new OwnershipGuard(userRepository, userInstitutionRepository, applicationRepository);

        assertDoesNotThrow(() -> guard.requireApplicationAccess("officer@aicte.gov.in", 55L));
    }

    @Test
    void getApplicationReturns403ForUnauthorizedInstitutionUser() throws Exception {
        User instUser = buildUser(1L, "inst-a@college.edu.in", RoleName.INSTITUTION);
        User otherUser = buildUser(2L, "inst-b@college.edu.in", RoleName.INSTITUTION);
        Institution otherInst = buildInstitution(200L, "Other College");
        Application otherApp = Application.builder()
                .id(55L)
                .title("EoA 2026-2027")
                .institution(otherInst)
                .createdBy(otherUser)
                .academicYear("2026-2027")
                .status(ApplicationStatus.DRAFT)
                .build();

        when(userRepository.findByEmail("inst-a@college.edu.in")).thenReturn(Optional.of(instUser));
        when(applicationRepository.findById(55L)).thenReturn(Optional.of(otherApp));
        when(userInstitutionRepository.existsByUserIdAndInstitutionId(1L, 200L)).thenReturn(false);

        MockMvc mockMvc = buildApplicationMockMvc();
        var auth = new UsernamePasswordAuthenticationToken("inst-a@college.edu.in", null, List.of());

        mockMvc.perform(get("/api/applications/55").principal(auth))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Access denied"));
    }

    @Test
    void createApplicationReturns403ForUnlinkedInstitution() throws Exception {
        User instUser = buildUser(1L, "inst-a@college.edu.in", RoleName.INSTITUTION);
        Institution otherInst = buildInstitution(200L, "Other College");

        when(institutionRepository.findById(200L)).thenReturn(Optional.of(otherInst));
        when(userRepository.findByEmail("inst-a@college.edu.in")).thenReturn(Optional.of(instUser));
        when(userInstitutionRepository.existsByUserIdAndInstitutionId(1L, 200L)).thenReturn(false);

        MockMvc mockMvc = buildApplicationMockMvc();
        var auth = new UsernamePasswordAuthenticationToken("inst-a@college.edu.in", null, List.of());

        String body = """
                {
                  "title": "Unauthorized Draft",
                  "institutionId": 200,
                  "academicYear": "2026-2027",
                  "description": "Should be rejected"
                }
                """;

        mockMvc.perform(post("/api/applications")
                        .principal(auth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Access denied"));
    }

    @Test
    void deleteApplicationReturns403ForUnauthorizedInstitutionUser() throws Exception {
        User instUser = buildUser(1L, "inst-a@college.edu.in", RoleName.INSTITUTION);
        User otherUser = buildUser(2L, "inst-b@college.edu.in", RoleName.INSTITUTION);
        Institution otherInst = buildInstitution(200L, "Other College");
        Application otherApp = Application.builder()
                .id(55L)
                .title("EoA 2026-2027")
                .institution(otherInst)
                .createdBy(otherUser)
                .academicYear("2026-2027")
                .status(ApplicationStatus.DRAFT)
                .build();

        when(userRepository.findByEmail("inst-a@college.edu.in")).thenReturn(Optional.of(instUser));
        when(applicationRepository.findById(55L)).thenReturn(Optional.of(otherApp));
        when(userInstitutionRepository.existsByUserIdAndInstitutionId(1L, 200L)).thenReturn(false);

        MockMvc mockMvc = buildApplicationMockMvc();
        var auth = new UsernamePasswordAuthenticationToken("inst-a@college.edu.in", null, List.of());

        mockMvc.perform(delete("/api/applications/55").principal(auth))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Access denied"));
    }

    @Test
    void listApplicationsWithUnlinkedInstitutionFilterThrowsAccessDenied() {
        User instUser = buildUser(1L, "inst-a@college.edu.in", RoleName.INSTITUTION);
        when(userRepository.findByEmail("inst-a@college.edu.in")).thenReturn(Optional.of(instUser));
        when(userInstitutionRepository.existsByUserIdAndInstitutionId(1L, 200L)).thenReturn(false);

        OwnershipGuard guard = new OwnershipGuard(userRepository, userInstitutionRepository, applicationRepository);
        ApplicationService service = new ApplicationService(applicationRepository, institutionRepository, guard, auditService);

        assertThrows(AccessDeniedException.class,
                () -> service.findAll(null, 200L, "inst-a@college.edu.in"));
    }

    private MockMvc buildApplicationMockMvc() {
        OwnershipGuard guard = new OwnershipGuard(userRepository, userInstitutionRepository, applicationRepository);
        ApplicationService service = new ApplicationService(applicationRepository, institutionRepository, guard, auditService);
        return MockMvcBuilders
                .standaloneSetup(new ApplicationController(service))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    private User buildUser(Long id, String email, RoleName roleName) {
        return User.builder()
                .id(id)
                .fullName("Test User " + id)
                .email(email)
                .password("hashed")
                .role(Role.builder().id((long) roleName.ordinal() + 1).name(roleName).build())
                .active(true)
                .build();
    }

    private Institution buildInstitution(Long id, String name) {
        return Institution.builder()
                .id(id)
                .name(name)
                .aicteCode("1-" + id)
                .state("Maharashtra")
                .city("Pune")
                .email("admin@" + id + ".edu.in")
                .active(true)
                .build();
    }
}
