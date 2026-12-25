package com.aicte.smartverify.activity.service;

import com.aicte.smartverify.application.entity.Application;
import com.aicte.smartverify.application.repository.ApplicationRepository;
import com.aicte.smartverify.auth.entity.User;
import com.aicte.smartverify.auth.entity.RoleName;
import com.aicte.smartverify.auth.repository.UserRepository;
import com.aicte.smartverify.common.exception.ResourceNotFoundException;
import com.aicte.smartverify.institution.repository.UserInstitutionRepository;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service @RequiredArgsConstructor
@Transactional(readOnly = true)
public class WorkspaceAccess {
    private final ApplicationRepository applications;
    private final UserRepository users;
    private final UserInstitutionRepository memberships;

    public User currentUser(Authentication auth) {
        if (auth == null || !auth.isAuthenticated()) throw new AccessDeniedException("Authentication required");
        User user = users.findByEmail(auth.getName().trim().toLowerCase(Locale.ROOT))
                .orElseThrow(() -> new AccessDeniedException("Account unavailable"));
        if (!user.isActive() || user.getRole() == null || user.getRole().getName() == null)
            throw new AccessDeniedException("Account unavailable");
        return user;
    }

    public boolean isReviewer(User user) {
        return user.getRole().getName() == RoleName.ADMIN || user.getRole().getName() == RoleName.OFFICER;
    }

    public Application requireApplication(Long id, User user) {
        if (id == null || id <= 0) throw new IllegalArgumentException("A positive application ID is required");
        Application app = applications.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Application", "id", id));
        boolean creator = app.getCreatedBy() != null && user.getId().equals(app.getCreatedBy().getId());
        if (!isReviewer(user) && !creator && !memberships.existsByUserIdAndInstitutionId(user.getId(), app.getInstitution().getId()))
            throw new AccessDeniedException("Application access denied");
        return app;
    }

    public List<Application> visibleApplications(User user) {
        if (isReviewer(user)) return applications.findAll();
        Map<Long, Application> visible = new LinkedHashMap<>();
        applications.findByCreatedById(user.getId()).forEach(app -> visible.put(app.getId(), app));
        var institutionIds = memberships.findByUserId(user.getId()).stream()
                .map(link -> link.getInstitution().getId()).distinct().toList();
        if (!institutionIds.isEmpty()) applications.findByInstitutionIdIn(institutionIds)
                .forEach(app -> visible.put(app.getId(), app));
        return List.copyOf(visible.values());
    }
}
