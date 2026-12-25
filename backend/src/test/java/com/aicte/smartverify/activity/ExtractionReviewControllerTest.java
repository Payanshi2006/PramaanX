package com.aicte.smartverify.activity;

import com.aicte.smartverify.activity.controller.*;
import com.aicte.smartverify.activity.service.ExtractionReviewService;
import com.aicte.smartverify.common.exception.GlobalExceptionHandler;
import java.util.List;
import org.junit.jupiter.api.*;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class ExtractionReviewControllerTest {
    ExtractionReviewService service = mock(ExtractionReviewService.class);
    MockMvc mvc;
    @BeforeEach void setup() {
        mvc = MockMvcBuilders.standaloneSetup(new ExtractionReviewController(service))
                .setControllerAdvice(new ActivityRequestErrors(), new GlobalExceptionHandler()).build();
    }
    @Test void returnsTheSharedEnvelopeAndPassesTheAuthenticatedPrincipal() throws Exception {
        var principal = new UsernamePasswordAuthenticationToken("user@example.edu","",List.of());
        when(service.list(7L,principal)).thenReturn(List.of());
        mvc.perform(get("/api/applications/7/extractions").principal(principal)).andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true)).andExpect(jsonPath("$.data").isArray());
        verify(service).list(7L,principal);
    }
    @Test void rejectsMalformedApplicationIdWithoutReachingTheService() throws Exception {
        mvc.perform(get("/api/applications/not-an-id/extractions")).andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }
}
