package com.aicte.smartverify.security;

import com.aicte.smartverify.application.entity.Application;
import com.aicte.smartverify.application.repository.ApplicationRepository;
import com.aicte.smartverify.auth.entity.RoleName;
import com.aicte.smartverify.auth.entity.User;
import com.aicte.smartverify.auth.repository.UserRepository;
import com.aicte.smartverify.common.exception.ResourceNotFoundException;
import com.aicte.smartverify.institution.repository.UserInstitutionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class OwnershipGuard {

    private final UserRepository userRepository;
    private final UserInstitutionRepository userInstitutionRepository;
    private final ApplicationRepository applicationRepository;

    @Transactional(readOnly = true)
    public User getCurrentUser(String email) {
        if (email == null || email.isBlank()) {
            throw new AccessDeniedException("Authentication required");
        }
        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
        return userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", normalizedEmail));
    }

    public boolean isPrivileged(User user) {
        RoleName role = user.getRole().getName();
        return role == RoleName.ADMIN || role == RoleName.OFFICER;
    }

    @Transactional(readOnly = true)
    public boolean canAccessInstitution(User user, Long institutionId) {
        if (institutionId == null) {
            return false;
        }
        return isPrivileged(user)
                || userInstitutionRepository.existsByUserIdAndInstitutionId(user.getId(), institutionId);
    }

    @Transactional(readOnly = true)
    public void requireInstitutionAccess(String email, Long institutionId) {
        User user = getCurrentUser(email);
        if (!canAccessInstitution(user, institutionId)) {
            throw new AccessDeniedException("You do not have access to this institution");
        }
    }

    @Transactional(readOnly = true)
    public boolean canAccessApplication(User user, Application application) {
        if (application == null) {
            return false;
        }
        if (isPrivileged(user)) {
            return true;
        }
        if (application.getCreatedBy() != null && user.getId().equals(application.getCreatedBy().getId())) {
            return true;
        }
        return application.getInstitution() != null
                && userInstitutionRepository.existsByUserIdAndInstitutionId(
                        user.getId(),
                        application.getInstitution().getId()
                );
    }

    @Transactional(readOnly = true)
    public void requireApplicationAccess(String email, Long applicationId) {
        User user = getCurrentUser(email);
        Application application = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Application", "id", applicationId));
        if (!canAccessApplication(user, application)) {
            throw new AccessDeniedException("You do not have access to this application");
        }
    }

    @Transactional(readOnly = true)
    public void requireApplicationAccess(String email, Application application) {
        User user = getCurrentUser(email);
        if (!canAccessApplication(user, application)) {
            throw new AccessDeniedException("You do not have access to this application");
        }
    }

    @Transactional(readOnly = true)
    public Set<Long> getAccessibleInstitutionIds(User user) {
        return userInstitutionRepository.findByUserId(user.getId())
                .stream()
                .map(link -> link.getInstitution().getId())
                .collect(Collectors.toSet());
    }
}
