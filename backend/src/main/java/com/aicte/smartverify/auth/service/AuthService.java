package com.aicte.smartverify.auth.service;

import com.aicte.smartverify.audit.entity.AuthAuditLog;
import com.aicte.smartverify.audit.repository.AuthAuditLogRepository;
import com.aicte.smartverify.auth.dto.AuthResponse;
import com.aicte.smartverify.auth.dto.LoginRequest;
import com.aicte.smartverify.auth.dto.RegisterRequest;
import com.aicte.smartverify.auth.dto.UserResponse;
import com.aicte.smartverify.auth.entity.Role;
import com.aicte.smartverify.auth.entity.RoleName;
import com.aicte.smartverify.auth.entity.User;
import com.aicte.smartverify.auth.repository.RoleRepository;
import com.aicte.smartverify.auth.repository.UserRepository;
import com.aicte.smartverify.common.exception.ResourceNotFoundException;
import com.aicte.smartverify.security.JwtService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final AuthAuditLogRepository authAuditLogRepository;

    @Value("${jwt.expiration-ms:${JWT_EXPIRATION_MS:86400000}}")
    private long expirationMs;

    @Transactional
    public UserResponse register(RegisterRequest request) {
        String normalizedEmail = normalizeEmail(request.getEmail());

        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new IllegalArgumentException("Email is already registered");
        }

        RoleName requestedRole = request.getRole() != null ? request.getRole() : RoleName.INSTITUTION;
        if (requestedRole != RoleName.INSTITUTION) {
            throw new IllegalArgumentException("Self-registration is only allowed for INSTITUTION accounts");
        }

        Role role = roleRepository.findByName(requestedRole)
                .orElseThrow(() -> new ResourceNotFoundException("Role", "name", requestedRole));

        User user = User.builder()
                .fullName(request.getFullName().trim())
                .email(normalizedEmail)
                .password(passwordEncoder.encode(request.getPassword()))
                .role(role)
                .active(true)
                .build();

        User saved = userRepository.save(user);
        return toUserResponse(saved);
    }

    @Transactional(noRollbackFor = AuthenticationException.class)
    public AuthResponse login(LoginRequest request) {
        String normalizedEmail = normalizeEmail(request.getEmail());

        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(normalizedEmail, request.getPassword())
            );
        } catch (AuthenticationException ex) {
            authAuditLogRepository.save(AuthAuditLog.builder()
                    .email(normalizedEmail)
                    .eventType("LOGIN_FAILURE")
                    .details("Authentication failed: " + ex.getClass().getSimpleName())
                    .build());
            log.warn("Login failed for email={}", normalizedEmail);
            throw ex;
        }

        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", normalizedEmail));

        String roleName = user.getRole().getName().name();
        String token = jwtService.generateToken(user.getEmail(), roleName);

        authAuditLogRepository.save(AuthAuditLog.builder()
                .userId(user.getId())
                .email(user.getEmail())
                .roleName(roleName)
                .eventType("LOGIN_SUCCESS")
                .details("User authenticated successfully")
                .build());
        log.info("Login succeeded for userId={} role={}", user.getId(), roleName);

        return AuthResponse.builder()
                .token(token)
                .tokenType("Bearer")
                .expiresInMs(expirationMs)
                .user(toUserResponse(user))
                .build();
    }

    @Transactional(readOnly = true)
    public UserResponse getCurrentUser(String email) {
        String normalizedEmail = normalizeEmail(email);
        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", normalizedEmail));
        return toUserResponse(user);
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private UserResponse toUserResponse(User user) {
        return UserResponse.builder()
                .id(user.getId())
                .fullName(user.getFullName())
                .email(user.getEmail())
                .role(user.getRole().getName())
                .build();
    }
}
