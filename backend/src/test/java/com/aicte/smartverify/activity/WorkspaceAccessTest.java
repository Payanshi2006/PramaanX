package com.aicte.smartverify.activity;

import com.aicte.smartverify.activity.service.WorkspaceAccess;
import com.aicte.smartverify.application.entity.Application;
import com.aicte.smartverify.application.repository.ApplicationRepository;
import com.aicte.smartverify.auth.entity.*;
import com.aicte.smartverify.auth.repository.UserRepository;
import com.aicte.smartverify.institution.entity.*;
import com.aicte.smartverify.institution.repository.UserInstitutionRepository;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import static org.mockito.Mockito.*;
import static org.assertj.core.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
class WorkspaceAccessTest {
    @Mock ApplicationRepository applications;
    @Mock UserRepository users;
    @Mock UserInstitutionRepository memberships;
    WorkspaceAccess access;
    User user;
    Application app;
    @BeforeEach void setup() {
        access = new WorkspaceAccess(applications, users, memberships);
        user = User.builder().id(1L).fullName("User").active(true).role(Role.builder().name(RoleName.INSTITUTION).build()).build();
        app = Application.builder().id(7L).createdBy(User.builder().id(2L).build()).institution(Institution.builder().id(9L).build()).build();
    }
    @Test void creatorCanReadButAnUnrelatedInstitutionCannot() {
        when(applications.findById(7L)).thenReturn(Optional.of(app));
        assertThatThrownBy(() -> access.requireApplication(7L, user)).isInstanceOf(AccessDeniedException.class);
        app.setCreatedBy(user);
        assertThat(access.requireApplication(7L, user)).isSameAs(app);
    }
    @Test void institutionMembershipGrantsAccess() {
        when(applications.findById(7L)).thenReturn(Optional.of(app));
        when(memberships.existsByUserIdAndInstitutionId(1L, 9L)).thenReturn(true);
        assertThat(access.requireApplication(7L, user)).isSameAs(app);
    }
    @Test void reviewerCanReadWithoutInstitutionMembership() {
        user.getRole().setName(RoleName.OFFICER);
        when(applications.findById(7L)).thenReturn(Optional.of(app));
        assertThat(access.requireApplication(7L, user)).isSameAs(app);
        verifyNoInteractions(memberships);
    }
    @Test void currentUserComesFromThePrincipalAndDisabledUsersAreRejected() {
        var auth = new UsernamePasswordAuthenticationToken("USER@example.edu", "", List.of());
        when(users.findByEmail("user@example.edu")).thenReturn(Optional.of(user));
        assertThat(access.currentUser(auth)).isSameAs(user);
        user.setActive(false);
        assertThatThrownBy(() -> access.currentUser(auth)).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> access.currentUser(null)).isInstanceOf(AccessDeniedException.class);
    }
    @Test void visibleListDeduplicatesCreatorAndMemberApplicationsWithoutGlobalQuery() {
        when(applications.findByCreatedById(1L)).thenReturn(List.of(app));
        when(memberships.findByUserId(1L)).thenReturn(List.of(UserInstitution.builder().institution(app.getInstitution()).build()));
        when(applications.findByInstitutionIdIn(List.of(9L))).thenReturn(List.of(app));
        assertThat(access.visibleApplications(user)).containsExactly(app);
        verify(applications, never()).findAll();
    }
}
