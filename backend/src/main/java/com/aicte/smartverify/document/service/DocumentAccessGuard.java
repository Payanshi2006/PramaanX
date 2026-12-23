package com.aicte.smartverify.document.service;

import com.aicte.smartverify.auth.entity.User;
import com.aicte.smartverify.auth.repository.UserRepository;
import com.aicte.smartverify.document.entity.Document;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

/**
 * ADMIN and OFFICER may open any document. Other users may open only their uploads.
 * TODO: switch to the UserInstitution mapping once it is merged.
 */
@Component
@RequiredArgsConstructor
public class DocumentAccessGuard {

    private final UserRepository userRepository;

    public boolean canAccess(Document document, Authentication authentication) {
        if (authentication == null) {
            return false;
        }
        boolean reviewer = authentication.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority())
                        || "ROLE_OFFICER".equals(a.getAuthority()));
        return reviewer || userRepository.findByEmail(authentication.getName())
                .map(User::getId)
                .filter(id -> id.equals(document.getUploadedBy()))
                .isPresent();
    }

    public void requireAccess(Document document, Authentication authentication) {
        if (!canAccess(document, authentication)) {
            throw new AccessDeniedException("Access denied");
        }
    }
}
