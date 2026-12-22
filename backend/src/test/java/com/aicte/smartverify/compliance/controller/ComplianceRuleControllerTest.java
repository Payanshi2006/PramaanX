package com.aicte.smartverify.compliance.controller;

import com.aicte.smartverify.common.exception.GlobalExceptionHandler;
import com.aicte.smartverify.common.exception.ResourceNotFoundException;
import com.aicte.smartverify.compliance.dto.ComplianceRuleResponse;
import com.aicte.smartverify.compliance.entity.RuleType;
import com.aicte.smartverify.compliance.service.ComplianceRuleService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Tests the HTTP layer on its own: request mapping, status codes, validation and the
 * shared error format. Role checks ({@code @PreAuthorize}) need the full security setup
 * and are not covered here.
 */
@ExtendWith(MockitoExtension.class)
class ComplianceRuleControllerTest {

    private static final String BASE = "/api/compliance/rules";

    private static final String VALID_BODY = """
            {
              "ruleCode": "EOA-DOC-01",
              "description": "Affidavit / undertaking is uploaded",
              "applicationCategory": "EOA",
              "ruleType": "REQUIRED_DOCUMENT",
              "requiredDocumentType": "AFFIDAVIT"
            }
            """;

    @Mock
    private ComplianceRuleService ruleService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(new ComplianceRuleController(ruleService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    private static ComplianceRuleResponse response(long id, String code, boolean active) {
        return ComplianceRuleResponse.builder()
                .id(id)
                .ruleCode(code)
                .description("Affidavit / undertaking is uploaded")
                .applicationCategory("EOA")
                .ruleType(RuleType.REQUIRED_DOCUMENT)
                .requiredDocumentType("AFFIDAVIT")
                .mandatory(true)
                .active(active)
                .build();
    }

    // ---------- POST ----------

    @Test
    void postCreatesRuleAndReturns201() throws Exception {
        when(ruleService.create(any())).thenReturn(response(1L, "EOA-DOC-01", true));

        mockMvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Compliance rule created"))
                .andExpect(jsonPath("$.data.id").value(1))
                .andExpect(jsonPath("$.data.ruleCode").value("EOA-DOC-01"))
                .andExpect(jsonPath("$.data.ruleType").value("REQUIRED_DOCUMENT"));
    }

    @Test
    void postWithMissingFieldsReturns400WithFieldErrors() throws Exception {
        mockMvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.data.ruleCode").exists())
                .andExpect(jsonPath("$.data.description").exists())
                .andExpect(jsonPath("$.data.applicationCategory").exists())
                .andExpect(jsonPath("$.data.ruleType").exists());
        verifyNoInteractions(ruleService);
    }

    @Test
    void postWithDuplicateCodeReturns400() throws Exception {
        when(ruleService.create(any()))
                .thenThrow(new IllegalArgumentException("Compliance rule already exists with code: EOA-DOC-01"));

        mockMvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Compliance rule already exists with code: EOA-DOC-01"));
    }

    // ---------- GET list ----------

    @Test
    void getListReturnsAllRules() throws Exception {
        when(ruleService.list(isNull(), isNull(), isNull()))
                .thenReturn(List.of(response(1L, "EOA-DOC-01", true), response(2L, "EOA-DOC-02", true)));

        mockMvc.perform(get(BASE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.length()").value(2))
                .andExpect(jsonPath("$.data[0].ruleCode").value("EOA-DOC-01"))
                .andExpect(jsonPath("$.data[1].ruleCode").value("EOA-DOC-02"));
    }

    @Test
    void getListPassesFiltersToTheService() throws Exception {
        when(ruleService.list("EOA", RuleType.REQUIRED_DOCUMENT, true))
                .thenReturn(List.of(response(1L, "EOA-DOC-01", true)));

        mockMvc.perform(get(BASE)
                        .param("category", "EOA")
                        .param("ruleType", "required_document")
                        .param("active", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1));
    }

    @Test
    void getListWithUnknownRuleTypeReturns400() throws Exception {
        mockMvc.perform(get(BASE).param("ruleType", "BOGUS"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value(
                        "Unknown rule type: BOGUS. Use REQUIRED_DOCUMENT, EXPIRY_CHECK or MANUAL_CHECK"));
        verifyNoInteractions(ruleService);
    }

    @Test
    void getListReturnsEmptyArrayWhenNothingMatches() throws Exception {
        when(ruleService.list(isNull(), isNull(), isNull())).thenReturn(List.of());

        mockMvc.perform(get(BASE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(0));
    }

    // ---------- GET one ----------

    @Test
    void getByIdReturnsTheRule() throws Exception {
        when(ruleService.getById(5L)).thenReturn(response(5L, "EOA-DOC-05", true));

        mockMvc.perform(get(BASE + "/5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(5))
                .andExpect(jsonPath("$.data.ruleCode").value("EOA-DOC-05"));
    }

    @Test
    void getByIdReturns404ForUnknownRule() throws Exception {
        when(ruleService.getById(99L)).thenThrow(new ResourceNotFoundException("Compliance rule", "id", 99L));

        mockMvc.perform(get(BASE + "/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Compliance rule not found with id: '99'"));
    }

    // ---------- PUT ----------

    @Test
    void putUpdatesTheRule() throws Exception {
        when(ruleService.update(eq(5L), any()))
                .thenReturn(response(5L, "EOA-DOC-01", true));

        mockMvc.perform(put(BASE + "/5").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Compliance rule updated"))
                .andExpect(jsonPath("$.data.id").value(5));
    }

    @Test
    void putWithInvalidBodyReturns400() throws Exception {
        mockMvc.perform(put(BASE + "/5").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Validation failed"));
        verifyNoInteractions(ruleService);
    }

    @Test
    void putReturns404ForUnknownRule() throws Exception {
        when(ruleService.update(eq(7L), any()))
                .thenThrow(new ResourceNotFoundException("Compliance rule", "id", 7L));

        mockMvc.perform(put(BASE + "/7").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isNotFound());
    }

    // ---------- DELETE ----------

    @Test
    void deleteDeactivatesTheRule() throws Exception {
        when(ruleService.deactivate(5L)).thenReturn(response(5L, "EOA-DOC-01", false));

        mockMvc.perform(delete(BASE + "/5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Compliance rule deactivated"))
                .andExpect(jsonPath("$.data.active").value(false));
    }

    @Test
    void deleteReturns404ForUnknownRule() throws Exception {
        when(ruleService.deactivate(8L)).thenThrow(new ResourceNotFoundException("Compliance rule", "id", 8L));

        mockMvc.perform(delete(BASE + "/8"))
                .andExpect(status().isNotFound());
    }
}
