package com.aicte.smartverify.security;

import com.aicte.smartverify.auth.controller.AuthController;
import com.aicte.smartverify.auth.dto.LoginRequest;
import com.aicte.smartverify.auth.service.AuthService;
import com.aicte.smartverify.common.exception.GlobalExceptionHandler;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.Base64;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class UnauthorizedAccessTest {

    private static final String TEST_SECRET = Base64.getEncoder()
            .encodeToString("test-secret-key-at-least-32-bytes-long!".getBytes());

    @Mock
    private AuthService authService;

    @Mock
    private UserDetailsService userDetailsService;

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void loginWithBadCredentialsReturns401() throws Exception {
        when(authService.login(any(LoginRequest.class)))
                .thenThrow(new BadCredentialsException("Bad credentials"));

        MockMvc mockMvc = MockMvcBuilders
                .standaloneSetup(new AuthController(authService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();

        String body = """
                {
                  "email": "user@college.edu.in",
                  "password": "WrongPassword123!"
                }
                """;

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Authentication failed"));
    }

    @Test
    void loginWithDisabledAccountReturns401() throws Exception {
        when(authService.login(any(LoginRequest.class)))
                .thenThrow(new DisabledException("Account is disabled"));

        MockMvc mockMvc = MockMvcBuilders
                .standaloneSetup(new AuthController(authService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();

        String body = """
                {
                  "email": "disabled@college.edu.in",
                  "password": "Password123!"
                }
                """;

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Authentication failed"));
    }

    @Test
    void jwtFilterLeavesContextEmptyWhenAuthorizationHeaderMissing() throws Exception {
        JwtService jwtService = new JwtService(TEST_SECRET, 60_000L);
        JwtAuthFilter filter = new JwtAuthFilter(jwtService, userDetailsService);

        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/applications");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, new MockFilterChain());

        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }

    @Test
    void jwtFilterLeavesContextEmptyWhenTokenIsTampered() throws Exception {
        JwtService jwtService = new JwtService(TEST_SECRET, 60_000L);
        JwtAuthFilter filter = new JwtAuthFilter(jwtService, userDetailsService);

        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/applications");
        request.addHeader(HttpHeaders.AUTHORIZATION, "Bearer invalid.tampered.token");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, new MockFilterChain());

        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }

    @Test
    void jwtFilterLeavesContextEmptyWhenUserIsDisabled() throws Exception {
        JwtService jwtService = new JwtService(TEST_SECRET, 60_000L);
        String token = jwtService.generateToken("disabled@college.edu.in", "INSTITUTION");

        UserDetails disabledUser = User.builder()
                .username("disabled@college.edu.in")
                .password("hashed")
                .authorities(List.of(new SimpleGrantedAuthority("ROLE_INSTITUTION")))
                .disabled(true)
                .build();
        when(userDetailsService.loadUserByUsername("disabled@college.edu.in")).thenReturn(disabledUser);

        JwtAuthFilter filter = new JwtAuthFilter(jwtService, userDetailsService);
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/applications");
        request.addHeader(HttpHeaders.AUTHORIZATION, "Bearer " + token);
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, new MockFilterChain());

        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }

    @Test
    void jwtFilterAuthenticatesValidTokenForEnabledUser() throws Exception {
        JwtService jwtService = new JwtService(TEST_SECRET, 60_000L);
        String token = jwtService.generateToken("inst@college.edu.in", "INSTITUTION");

        UserDetails enabledUser = User.builder()
                .username("inst@college.edu.in")
                .password("hashed")
                .authorities(List.of(new SimpleGrantedAuthority("ROLE_INSTITUTION")))
                .disabled(false)
                .build();
        when(userDetailsService.loadUserByUsername("inst@college.edu.in")).thenReturn(enabledUser);

        JwtAuthFilter filter = new JwtAuthFilter(jwtService, userDetailsService);
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/applications");
        request.addHeader(HttpHeaders.AUTHORIZATION, "Bearer " + token);
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, new MockFilterChain());

        assertNotNull(SecurityContextHolder.getContext().getAuthentication());
        assertEquals("inst@college.edu.in", SecurityContextHolder.getContext().getAuthentication().getName());
    }
}
