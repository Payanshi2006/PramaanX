package com.aicte.smartverify.security;

import com.aicte.smartverify.config.CorsConfig;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;

import java.util.Base64;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class JwtRouteSecurityTest {

    private static final String TEST_SECRET = Base64.getEncoder()
            .encodeToString("integration-test-jwt-secret-32-bytes!".getBytes());

    private static final String OTHER_SECRET = Base64.getEncoder()
            .encodeToString("different-signing-key-32-bytes-long!!".getBytes());

    @Mock
    private UserDetailsService userDetailsService;

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "/api/auth/me",
            "/api/users/me",
            "/api/institutions",
            "/api/applications",
            "/api/documents/1",
            "/api/anomalies/1",
            "/api/verification/1",
            "/api/compliance/rules",
            "/api/audit/1",
            "/api/dashboard/summary",
            "/api/notifications",
            "/api/reports/1"
    })
    void validJwtAuthenticatesRequestsAcrossAllModuleRoutes(String path) throws Exception {
        JwtService jwtService = new JwtService(TEST_SECRET, 60_000L);
        String token = jwtService.generateToken("officer@smartverify.local", "OFFICER");

        UserDetails officer = User.builder()
                .username("officer@smartverify.local")
                .password("hashed")
                .authorities(List.of(new SimpleGrantedAuthority("ROLE_OFFICER")))
                .build();
        when(userDetailsService.loadUserByUsername("officer@smartverify.local")).thenReturn(officer);

        JwtAuthFilter filter = new JwtAuthFilter(jwtService, userDetailsService);
        MockHttpServletRequest request = new MockHttpServletRequest("GET", path);
        request.addHeader(HttpHeaders.AUTHORIZATION, "Bearer " + token);

        filter.doFilter(request, new MockHttpServletResponse(), new MockFilterChain());

        assertNotNull(SecurityContextHolder.getContext().getAuthentication());
        assertEquals("officer@smartverify.local", SecurityContextHolder.getContext().getAuthentication().getName());
        assertTrue(SecurityContextHolder.getContext().getAuthentication().getAuthorities()
                .stream().anyMatch(a -> "ROLE_OFFICER".equals(a.getAuthority())));
    }

    @Test
    void jwtSignedWithDifferentSecretIsRejected() throws Exception {
        JwtService issuer = new JwtService(OTHER_SECRET, 60_000L);
        JwtService verifier = new JwtService(TEST_SECRET, 60_000L);
        String forgedToken = issuer.generateToken("admin@smartverify.local", "ADMIN");

        assertFalse(verifier.isTokenValid(forgedToken));

        JwtAuthFilter filter = new JwtAuthFilter(verifier, userDetailsService);
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/applications");
        request.addHeader(HttpHeaders.AUTHORIZATION, "Bearer " + forgedToken);

        filter.doFilter(request, new MockHttpServletResponse(), new MockFilterChain());

        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }

    @Test
    void jwtServiceRejectsShortOrBlankSecret() {
        String shortSecret = Base64.getEncoder().encodeToString("too-short".getBytes());
        assertThrows(IllegalStateException.class, () -> new JwtService("", 60_000L));
        assertThrows(IllegalStateException.class, () -> new JwtService(shortSecret, 60_000L));
    }

    @Test
    void corsConfigAllowsConfiguredOriginsAndExposesDownloadHeaders() {
        CorsConfig corsConfig = new CorsConfig();
        ReflectionTestUtils.setField(corsConfig, "allowedOriginsRaw", "http://localhost:5173, http://localhost:3000");

        CorsConfigurationSource source = corsConfig.corsConfigurationSource();
        CorsConfiguration config = source.getCorsConfiguration(new MockHttpServletRequest("OPTIONS", "/api/reports/1"));

        assertNotNull(config);
        assertTrue(config.getAllowedOrigins().contains("http://localhost:5173"));
        assertTrue(config.getAllowedOrigins().contains("http://localhost:3000"));
        assertFalse(config.getAllowedOrigins().contains("https://evil.example.com"));
        assertTrue(config.getExposedHeaders().contains("Content-Disposition"));
        assertTrue(config.getExposedHeaders().contains("Authorization"));
        assertTrue(config.getAllowedHeaders().contains("Cache-Control"));
    }
}
