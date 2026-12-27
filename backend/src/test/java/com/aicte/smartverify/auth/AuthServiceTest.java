package com.aicte.smartverify.auth;

import com.aicte.smartverify.audit.entity.AuthAuditLog;
import com.aicte.smartverify.audit.repository.AuthAuditLogRepository;
import com.aicte.smartverify.auth.controller.AuthController;
import com.aicte.smartverify.auth.dto.AuthResponse;
import com.aicte.smartverify.auth.dto.LoginRequest;
import com.aicte.smartverify.auth.dto.RegisterRequest;
import com.aicte.smartverify.auth.dto.UserResponse;
import com.aicte.smartverify.auth.entity.Role;
import com.aicte.smartverify.auth.entity.RoleName;
import com.aicte.smartverify.auth.entity.User;
import com.aicte.smartverify.auth.repository.RoleRepository;
import com.aicte.smartverify.auth.repository.UserRepository;
import com.aicte.smartverify.auth.service.AuthService;
import com.aicte.smartverify.common.exception.GlobalExceptionHandler;
import com.aicte.smartverify.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private RoleRepository roleRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private JwtService jwtService;

    @Mock
    private AuthAuditLogRepository authAuditLogRepository;

    private AuthService authService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        authService = new AuthService(
                userRepository,
                roleRepository,
                passwordEncoder,
                authenticationManager,
                jwtService,
                authAuditLogRepository
        );
        ReflectionTestUtils.setField(authService, "expirationMs", 86_400_000L);
        mockMvc = MockMvcBuilders
                .standaloneSetup(new AuthController(authService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void registerRejectsDuplicateEmail() {
        when(userRepository.existsByEmail("dup@college.edu.in")).thenReturn(true);

        RegisterRequest req = RegisterRequest.builder()
                .fullName("Dup User")
                .email("  DUP@COLLEGE.EDU.IN ")
                .password("StrongPassword123!")
                .build();

        assertThrows(IllegalArgumentException.class, () -> authService.register(req));
        verify(userRepository, never()).save(any());
    }

    @Test
    void registerRejectsAdminAndOfficerSelfRegistration() {
        when(userRepository.existsByEmail("evil@college.edu.in")).thenReturn(false);

        RegisterRequest adminReq = RegisterRequest.builder()
                .fullName("Evil")
                .email("evil@college.edu.in")
                .password("StrongPassword123!")
                .role(RoleName.ADMIN)
                .build();

        RegisterRequest officerReq = RegisterRequest.builder()
                .fullName("Evil")
                .email("evil@college.edu.in")
                .password("StrongPassword123!")
                .role(RoleName.OFFICER)
                .build();

        assertThrows(IllegalArgumentException.class, () -> authService.register(adminReq));
        assertThrows(IllegalArgumentException.class, () -> authService.register(officerReq));
        verify(userRepository, never()).save(any());
    }

    @Test
    void registerDefaultsToInstitutionAndHashesPassword() {
        Role instRole = Role.builder().id(3L).name(RoleName.INSTITUTION).build();
        when(userRepository.existsByEmail("new@college.edu.in")).thenReturn(false);
        when(roleRepository.findByName(RoleName.INSTITUTION)).thenReturn(Optional.of(instRole));
        when(passwordEncoder.encode("StrongPassword123!")).thenReturn("$2a$10$hashedvalue");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(42L);
            return u;
        });

        RegisterRequest req = RegisterRequest.builder()
                .fullName("  New Principal  ")
                .email("  NEW@COLLEGE.EDU.IN ")
                .password("StrongPassword123!")
                .role(null)
                .build();

        UserResponse response = authService.register(req);

        assertEquals(42L, response.getId());
        assertEquals("New Principal", response.getFullName());
        assertEquals("new@college.edu.in", response.getEmail());
        assertEquals(RoleName.INSTITUTION, response.getRole());

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());
        assertNotEquals("StrongPassword123!", userCaptor.getValue().getPassword());
        assertEquals("$2a$10$hashedvalue", userCaptor.getValue().getPassword());
    }

    @Test
    void loginSuccessIssuesTokenAndAuditsEvent() {
        Role instRole = Role.builder().id(3L).name(RoleName.INSTITUTION).build();
        User user = User.builder()
                .id(7L)
                .fullName("Principal")
                .email("inst@college.edu.in")
                .password("$2a$10$hashed")
                .role(instRole)
                .active(true)
                .build();

        when(userRepository.findByEmail("inst@college.edu.in")).thenReturn(Optional.of(user));
        when(jwtService.generateToken("inst@college.edu.in", "INSTITUTION")).thenReturn("jwt-token");

        AuthResponse response = authService.login(LoginRequest.builder()
                .email("INST@COLLEGE.EDU.IN")
                .password("StrongPassword123!")
                .build());

        assertEquals("jwt-token", response.getToken());
        assertEquals("Bearer", response.getTokenType());
        assertEquals(86_400_000L, response.getExpiresInMs());

        ArgumentCaptor<AuthAuditLog> auditCaptor = ArgumentCaptor.forClass(AuthAuditLog.class);
        verify(authAuditLogRepository).save(auditCaptor.capture());
        assertEquals("LOGIN_SUCCESS", auditCaptor.getValue().getEventType());
        assertEquals(7L, auditCaptor.getValue().getUserId());
        assertEquals("INSTITUTION", auditCaptor.getValue().getRoleName());
    }

    @Test
    void loginFailureRethrowsAndAuditsWithoutStoringPassword() {
        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenThrow(new BadCredentialsException("Bad credentials"));

        LoginRequest req = LoginRequest.builder()
                .email("User@College.edu.in")
                .password("WrongSecret!")
                .build();

        assertThrows(BadCredentialsException.class, () -> authService.login(req));

        ArgumentCaptor<AuthAuditLog> auditCaptor = ArgumentCaptor.forClass(AuthAuditLog.class);
        verify(authAuditLogRepository).save(auditCaptor.capture());
        assertEquals("LOGIN_FAILURE", auditCaptor.getValue().getEventType());
        assertNull(auditCaptor.getValue().getUserId());
        assertEquals("user@college.edu.in", auditCaptor.getValue().getEmail());
        assertEquals("Authentication failed: BadCredentialsException", auditCaptor.getValue().getDetails());
    }

    @Test
    void registerEndpointRejectsWeakPasswordAndInvalidEmail() throws Exception {
        String body = """
                {
                  "fullName": "",
                  "email": "invalid-email",
                  "password": "short"
                }
                """;

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.data.fullName").exists())
                .andExpect(jsonPath("$.data.email").exists())
                .andExpect(jsonPath("$.data.password").exists());
    }
}
