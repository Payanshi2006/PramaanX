package com.aicte.smartverify.institution;

import com.aicte.smartverify.auth.entity.Role;
import com.aicte.smartverify.auth.entity.RoleName;
import com.aicte.smartverify.auth.entity.User;
import com.aicte.smartverify.auth.repository.UserRepository;
import com.aicte.smartverify.common.exception.GlobalExceptionHandler;
import com.aicte.smartverify.common.exception.ResourceNotFoundException;
import com.aicte.smartverify.institution.controller.InstitutionController;
import com.aicte.smartverify.institution.dto.InstitutionRequest;
import com.aicte.smartverify.institution.dto.InstitutionResponse;
import com.aicte.smartverify.institution.entity.Institution;
import com.aicte.smartverify.institution.entity.UserInstitution;
import com.aicte.smartverify.institution.repository.InstitutionRepository;
import com.aicte.smartverify.institution.repository.UserInstitutionRepository;
import com.aicte.smartverify.institution.service.InstitutionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class InstitutionServiceTest {

    @Mock
    private InstitutionRepository institutionRepository;

    @Mock
    private UserInstitutionRepository userInstitutionRepository;

    @Mock
    private UserRepository userRepository;

    private InstitutionService institutionService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        institutionService = new InstitutionService(institutionRepository, userInstitutionRepository, userRepository);
        mockMvc = MockMvcBuilders
                .standaloneSetup(new InstitutionController(institutionService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void createByInstitutionUserLinksCreatorAsPrimaryContact() {
        User instUser = buildUser(1L, "principal@abc.edu.in", RoleName.INSTITUTION);
        when(institutionRepository.existsByAicteCode("1-987654321")).thenReturn(false);
        when(userRepository.findByEmail("principal@abc.edu.in")).thenReturn(Optional.of(instUser));
        when(institutionRepository.save(any(Institution.class))).thenAnswer(inv -> {
            Institution inst = inv.getArgument(0);
            inst.setId(10L);
            return inst;
        });

        InstitutionRequest request = buildRequest("  ABC Engineering College  ", "1-987654321", "ADMIN@ABC.EDU.IN");
        InstitutionResponse response = institutionService.create(request, "principal@abc.edu.in");

        assertEquals(10L, response.getId());
        assertEquals("ABC Engineering College", response.getName());
        assertEquals("admin@abc.edu.in", response.getEmail());

        ArgumentCaptor<UserInstitution> linkCaptor = ArgumentCaptor.forClass(UserInstitution.class);
        verify(userInstitutionRepository).save(linkCaptor.capture());
        assertTrue(linkCaptor.getValue().isPrimaryContact());
        assertEquals(1L, linkCaptor.getValue().getUser().getId());
        assertEquals(10L, linkCaptor.getValue().getInstitution().getId());
    }

    @Test
    void createByOfficerDoesNotCreateUserInstitutionLink() {
        User officer = buildUser(2L, "officer@aicte.gov.in", RoleName.OFFICER);
        when(institutionRepository.existsByAicteCode("1-111111111")).thenReturn(false);
        when(userRepository.findByEmail("officer@aicte.gov.in")).thenReturn(Optional.of(officer));
        when(institutionRepository.save(any(Institution.class))).thenAnswer(inv -> {
            Institution inst = inv.getArgument(0);
            inst.setId(11L);
            return inst;
        });

        institutionService.create(buildRequest("XYZ College", "1-111111111", "info@xyz.edu.in"), "officer@aicte.gov.in");

        verify(userInstitutionRepository, never()).save(any());
    }

    @Test
    void createRejectsDuplicateAicteCode() {
        when(institutionRepository.existsByAicteCode("1-999")).thenReturn(true);

        assertThrows(IllegalArgumentException.class,
                () -> institutionService.create(buildRequest("Dup", "1-999", "a@b.edu.in"), "user@b.edu.in"));
    }

    @Test
    void updateRejectsDuplicateAicteCodeWhenChanged() {
        Institution existing = buildInstitution(10L, "Old Name", "1-100");
        when(institutionRepository.findById(10L)).thenReturn(Optional.of(existing));
        when(institutionRepository.existsByAicteCode("1-200")).thenReturn(true);

        assertThrows(IllegalArgumentException.class,
                () -> institutionService.update(10L, buildRequest("New Name", "1-200", "new@abc.edu.in")));
    }

    @Test
    void deleteRemovesExistingInstitution() {
        Institution existing = buildInstitution(10L, "ABC College", "1-100");
        when(institutionRepository.findById(10L)).thenReturn(Optional.of(existing));

        institutionService.delete(10L);

        verify(institutionRepository).delete(existing);
    }

    @Test
    void getMissingInstitutionReturns404() throws Exception {
        when(institutionRepository.findById(404L)).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/institutions/404"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void postInstitutionReturns201WhenValid() throws Exception {
        User officer = buildUser(2L, "officer@aicte.gov.in", RoleName.OFFICER);
        when(institutionRepository.existsByAicteCode("1-5555555")).thenReturn(false);
        when(userRepository.findByEmail("officer@aicte.gov.in")).thenReturn(Optional.of(officer));
        when(institutionRepository.save(any(Institution.class))).thenAnswer(inv -> {
            Institution inst = inv.getArgument(0);
            inst.setId(25L);
            return inst;
        });

        var auth = new UsernamePasswordAuthenticationToken("officer@aicte.gov.in", null, List.of());
        String body = """
                {
                  "name": "Pune Tech Institute",
                  "aicteCode": "1-5555555",
                  "state": "Maharashtra",
                  "city": "Pune",
                  "email": "admin@punetech.edu.in"
                }
                """;

        mockMvc.perform(post("/api/institutions")
                        .principal(auth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value(25))
                .andExpect(jsonPath("$.data.aicteCode").value("1-5555555"));
    }

    @Test
    void postInstitutionReturns400OnValidationErrors() throws Exception {
        var auth = new UsernamePasswordAuthenticationToken("officer@aicte.gov.in", null, List.of());
        String body = """
                {
                  "name": "",
                  "aicteCode": "",
                  "state": "",
                  "city": "",
                  "email": "not-an-email"
                }
                """;

        mockMvc.perform(post("/api/institutions")
                        .principal(auth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.data.name").exists())
                .andExpect(jsonPath("$.data.email").exists());
    }

    @Test
    void findByIdThrowsWhenMissing() {
        when(institutionRepository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> institutionService.findById(99L));
    }

    private InstitutionRequest buildRequest(String name, String aicteCode, String email) {
        return InstitutionRequest.builder()
                .name(name)
                .aicteCode(aicteCode)
                .state("Maharashtra")
                .city("Pune")
                .email(email)
                .build();
    }

    private Institution buildInstitution(Long id, String name, String aicteCode) {
        return Institution.builder()
                .id(id)
                .name(name)
                .aicteCode(aicteCode)
                .state("Maharashtra")
                .city("Pune")
                .email("admin@abc.edu.in")
                .active(true)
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
