package com.aicte.smartverify.document;

import com.aicte.smartverify.auth.entity.User;
import com.aicte.smartverify.auth.repository.UserRepository;
import com.aicte.smartverify.document.entity.Document;
import com.aicte.smartverify.document.service.DocumentAccessGuard;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DocumentAccessGuardTest {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private DocumentAccessGuard accessGuard;

    private Document sampleDocument(long ownerId) {
        return Document.builder().id(10L).applicationId(5L).uploadedBy(ownerId).build();
    }

    @Test
    void blocksUnauthenticatedFileAccess() {
        Document doc = sampleDocument(42L);
        assertFalse(accessGuard.canAccess(doc, null));
        assertThrows(AccessDeniedException.class, () -> accessGuard.requireAccess(doc, null));
    }

    @Test
    void blocksDifferentInstitutionUserFromDownloadingFile() {
        Document doc = sampleDocument(42L);
        Authentication intruder = new UsernamePasswordAuthenticationToken(
                "other@college.edu",
                "unused",
                List.of(new SimpleGrantedAuthority("ROLE_INSTITUTION"))
        );
        when(userRepository.findByEmail("other@college.edu"))
                .thenReturn(Optional.of(User.builder().id(99L).email("other@college.edu").build()));

        assertFalse(accessGuard.canAccess(doc, intruder));
        assertThrows(AccessDeniedException.class, () -> accessGuard.requireAccess(doc, intruder));
    }

    @Test
    void allowsOwnerOfficerAndAdminToAccessFile() {
        Document doc = sampleDocument(42L);
        Authentication owner = new UsernamePasswordAuthenticationToken(
                "owner@college.edu",
                "unused",
                List.of(new SimpleGrantedAuthority("ROLE_INSTITUTION"))
        );
        when(userRepository.findByEmail("owner@college.edu"))
                .thenReturn(Optional.of(User.builder().id(42L).email("owner@college.edu").build()));
        assertTrue(accessGuard.canAccess(doc, owner));

        Authentication officer = new UsernamePasswordAuthenticationToken(
                "officer@aicte.gov.in",
                "unused",
                List.of(new SimpleGrantedAuthority("ROLE_OFFICER"))
        );
        assertTrue(accessGuard.canAccess(doc, officer));

        Authentication admin = new UsernamePasswordAuthenticationToken(
                "admin@aicte.gov.in",
                "unused",
                List.of(new SimpleGrantedAuthority("ROLE_ADMIN"))
        );
        assertTrue(accessGuard.canAccess(doc, admin));
    }
}
