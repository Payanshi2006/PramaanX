package com.aicte.smartverify.activity;

import com.aicte.smartverify.activity.controller.*;
import com.aicte.smartverify.activity.service.ApplicationUploadService;
import com.aicte.smartverify.audit.controller.AuditController;
import com.aicte.smartverify.audit.service.AuditQueryService;
import com.aicte.smartverify.notification.controller.NotificationController;
import com.aicte.smartverify.notification.service.NotificationService;
import com.aicte.smartverify.dashboard.controller.DashboardController;
import com.aicte.smartverify.dashboard.dto.DashboardSummary;
import com.aicte.smartverify.dashboard.service.DashboardService;
import com.aicte.smartverify.document.dto.DocumentResponseDto;
import com.aicte.smartverify.document.repository.DocumentTypeRepository;
import com.aicte.smartverify.common.exception.GlobalExceptionHandler;
import java.util.*;
import org.junit.jupiter.api.*;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class ActivityControllerTest {
    private final AuditQueryService audit = mock(AuditQueryService.class);
    private final NotificationService notifications = mock(NotificationService.class);
    private final DashboardService dashboard = mock(DashboardService.class);
    private final ApplicationUploadService uploads = mock(ApplicationUploadService.class);
    private final DocumentTypeRepository types = mock(DocumentTypeRepository.class);
    private final UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken("user@example.edu", "", List.of());
    private MockMvc mvc;
    @BeforeEach void setup() {
        mvc = MockMvcBuilders.standaloneSetup(new AuditController(audit), new NotificationController(notifications),
                new DashboardController(dashboard), new ApplicationUploadController(uploads, types))
                .setControllerAdvice(new ActivityRequestErrors(), new GlobalExceptionHandler()).build();
    }
    @Test void malformedActivityParametersReturn400RatherThan500() throws Exception {
        mvc.perform(get("/api/audit/7").param("page", "not-a-number").principal(auth))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.success").value(false));
        verifyNoInteractions(audit);
    }
    @Test void malformedReadJsonReturns400WithoutChangingNotifications() throws Exception {
        mvc.perform(post("/api/notifications/read").contentType(MediaType.APPLICATION_JSON)
                .content("{\"ids\":[\"not-an-id\"]}").principal(auth))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(notifications);
    }
    @Test void forbiddenAuditHistoryUsesTheShared403Envelope() throws Exception {
        when(audit.list(7L, 0, 20, auth)).thenThrow(new AccessDeniedException("Denied"));
        mvc.perform(get("/api/audit/7").principal(auth)).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false));
    }
    @Test void summaryAndReadResultsUseTheSharedEnvelope() throws Exception {
        when(dashboard.summary(auth)).thenReturn(new DashboardSummary(2, 3, 1, Map.of("DRAFT",2L), Map.of("UPLOADED",3L)));
        mvc.perform(get("/api/dashboard/summary").principal(auth)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.applications").value(2)).andExpect(jsonPath("$.data.documents").value(3));
        when(notifications.markRead(List.of(8L), auth)).thenReturn(0L);
        mvc.perform(post("/api/notifications/read").contentType(MediaType.APPLICATION_JSON).content("{\"ids\":[8]}").principal(auth))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.unreadCount").value(0));
    }
    @Test void nestedUploadForwardsPrincipalWithoutTrustingExtraIdentityFields() throws Exception {
        when(uploads.upload(eq(7L), any(), eq("NOC"), eq(auth)))
                .thenReturn(DocumentResponseDto.builder().id(9L).applicationId(7L).build());
        mvc.perform(multipart("/api/applications/7/documents")
                .file(new MockMultipartFile("file","noc.pdf","application/pdf", new byte[]{1}))
                .param("documentTypeCode","NOC").param("uploadedBy","999").param("institutionId","999").principal(auth))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.data.applicationId").value(7));
        verify(uploads).upload(eq(7L), any(), eq("NOC"), eq(auth));
    }
}
