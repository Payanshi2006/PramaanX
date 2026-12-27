package com.aicte.smartverify.security;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetailsService;

import javax.crypto.SecretKey;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class JwtExpiryTest {

    private static final String TEST_SECRET = Base64.getEncoder()
            .encodeToString("expiry-test-secret-key-32-bytes-long!".getBytes());

    @Mock
    private UserDetailsService userDetailsService;

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void validTokenExtractsUsernameAndRole() {
        JwtService jwtService = new JwtService(TEST_SECRET, 60_000L);
        String token = jwtService.generateToken("user@college.edu.in", "INSTITUTION");

        assertTrue(jwtService.isTokenValid(token));
        assertTrue(jwtService.isTokenValid(token, "user@college.edu.in"));
        assertFalse(jwtService.isTokenExpired(token));
        assertEquals("user@college.edu.in", jwtService.extractUsername(token));
        assertEquals("INSTITUTION", jwtService.extractRole(token));
    }

    @Test
    void expiredTokenIsRejectedByJwtServiceAndFilter() throws Exception {
        JwtService jwtService = new JwtService(TEST_SECRET, 60_000L);
        String expiredToken = buildExpiredToken("user@college.edu.in", "OFFICER");

        assertFalse(jwtService.isTokenValid(expiredToken));
        assertFalse(jwtService.isTokenValid(expiredToken, "user@college.edu.in"));

        JwtAuthFilter filter = new JwtAuthFilter(jwtService, userDetailsService);
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/applications");
        request.addHeader(HttpHeaders.AUTHORIZATION, "Bearer " + expiredToken);

        filter.doFilter(request, new MockHttpServletResponse(), new MockFilterChain());

        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verifyNoInteractions(userDetailsService);
    }

    @Test
    void validTokenFailsForWrongExpectedUsername() {
        JwtService jwtService = new JwtService(TEST_SECRET, 60_000L);
        String token = jwtService.generateToken("user-a@college.edu.in", "INSTITUTION");

        assertFalse(jwtService.isTokenValid(token, "user-b@college.edu.in"));
        assertFalse(jwtService.isTokenValid(token, ""));
        assertFalse(jwtService.isTokenValid(token, null));
    }

    @Test
    void extraClaimsCannotOverrideSubjectOrRole() {
        JwtService jwtService = new JwtService(TEST_SECRET, 60_000L);
        String token = jwtService.generateToken(
                "inst@college.edu.in",
                "INSTITUTION",
                Map.of("sub", "admin@aicte.gov.in", "role", "ADMIN", "custom", "value")
        );

        assertEquals("inst@college.edu.in", jwtService.extractUsername(token));
        assertEquals("INSTITUTION", jwtService.extractRole(token));
        assertEquals("value", jwtService.extractClaim(token, claims -> claims.get("custom", String.class)));
    }

    @Test
    void rejectsNonPositiveExpirationMs() {
        assertThrows(IllegalStateException.class, () -> new JwtService(TEST_SECRET, 0L));
        assertThrows(IllegalStateException.class, () -> new JwtService(TEST_SECRET, -5000L));
    }

    private String buildExpiredToken(String username, String role) {
        SecretKey key = Keys.hmacShaKeyFor(Decoders.BASE64.decode(TEST_SECRET));
        Instant issuedAt = Instant.now().minusSeconds(120);
        Instant expiredAt = Instant.now().minusSeconds(60);
        return Jwts.builder()
                .subject(username)
                .claim(JwtService.ROLE_CLAIM, role)
                .issuedAt(Date.from(issuedAt))
                .expiration(Date.from(expiredAt))
                .signWith(key, Jwts.SIG.HS256)
                .compact();
    }
}
