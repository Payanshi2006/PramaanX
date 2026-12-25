package com.aicte.smartverify.verification.controller;

import com.aicte.smartverify.common.exception.GlobalExceptionHandler;
import com.aicte.smartverify.common.exception.ResourceNotFoundException;
import com.aicte.smartverify.verification.dto.VerificationRecordResponse;
import com.aicte.smartverify.verification.entity.VerificationMethod;
import com.aicte.smartverify.verification.entity.VerificationStatus;
import com.aicte.smartverify.verification.service.VerificationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class VerificationControllerTest {

    private static final String BASE = "/api/verification";

    @Mock
    private VerificationService verificationService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(new VerificationController(verificationService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    private VerificationRecordResponse sample(long id, VerificationStatus status) {
        return VerificationRecordResponse.builder().id(id).applicationId(100L).documentId(55L)
                .method(VerificationMethod.QR).status(status).responseSummary("Summary")
                .needsHumanReview(status == VerificationStatus.MANUAL_REVIEW_REQUIRED).build();
    }

    @Test
    void postVerifyReturns201AndMissingAppIdReturns400() throws Exception {
        when(verificationService.verifyDocument(eq(55L), any()))
                .thenReturn(sample(1L, VerificationStatus.MANUAL_REVIEW_REQUIRED));

        mockMvc.perform(post(BASE + "/55").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"applicationId\":100,\"qrPayloadOverride\":\"https://bad.test\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("MANUAL_REVIEW_REQUIRED"));

        mockMvc.perform(post(BASE + "/55").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void postUploadAndGetEndpointsWork() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "qr.png", "image/png", new byte[]{1, 2});
        when(verificationService.verifyUploadedFile(eq(55L), eq(100L), eq("qr.png"), eq("image/png"), any(), any(), any()))
                .thenReturn(sample(2L, VerificationStatus.VERIFICATION_PENDING));
        when(verificationService.getHistory(55L)).thenReturn(List.of(sample(2L, VerificationStatus.VERIFICATION_PENDING)));
        when(verificationService.getLatest(99L)).thenThrow(new ResourceNotFoundException("Verification record", "documentId", 99L));
        when(verificationService.getApplicationSummary(100L)).thenReturn(Map.of("VERIFIED", 1L));

        mockMvc.perform(multipart(BASE + "/55/upload").file(file).param("applicationId", "100"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.id").value(2));
        mockMvc.perform(get(BASE + "/55/history"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1));
        mockMvc.perform(get(BASE + "/99/latest"))
                .andExpect(status().isNotFound());
        mockMvc.perform(get(BASE + "/applications/100/summary"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.VERIFIED").value(1));
    }
}
