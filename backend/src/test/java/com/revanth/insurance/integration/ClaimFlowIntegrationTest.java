package com.revanth.insurance.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.revanth.insurance.repository.ClaimRepository;
import com.revanth.insurance.repository.PolicyHolderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * End-to-end tests through the real HTTP layer, security and PostgreSQL.
 * Covers verification test cases TC-03-01 .. TC-03-07 plus a few security checks.
 * Users come from db/demo (password Password@123).
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ClaimFlowIntegrationTest {

    private static final String AUTH = "Authorization";

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private ClaimRepository claimRepository;
    @Autowired
    private PolicyHolderRepository holderRepository;

    private String holder1;
    private String holder2;
    private String officer1;
    private String officer2;
    private String manager1;
    private String auditor1;
    private Long raviHolderId;

    @BeforeEach
    void login() throws Exception {
        holder1 = token("holder1");
        holder2 = token("holder2");
        officer1 = token("officer1");
        officer2 = token("officer2");
        manager1 = token("manager1");
        auditor1 = token("auditor1");
        raviHolderId = holderRepository.findByEmail("ravi@example.com").orElseThrow().getId();
    }

    // ---------------------------------------------------------------- TC-03-01

    @Test
    void tc01_validClaimIsSubmitted() throws Exception {
        Long policyId = activePolicy("MOTOR", "500000");

        fileClaim(holder1, policyId, LocalDate.now().minusDays(5), "30000")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("SUBMITTED"))
                .andExpect(jsonPath("$.claimNumber", startsWith("CLM-")))
                .andExpect(jsonPath("$.duplicateFlag").value(false));
    }

    // ---------------------------------------------------------------- TC-03-02

    @Test
    void tc02_claimOnExpiredPolicyIsRejected() throws Exception {
        LocalDate start = LocalDate.now().minusYears(2);
        LocalDate end = LocalDate.now().minusYears(1);
        Long policyId = createPolicy("MOTOR", "500000", start, end);

        fileClaim(holder1, policyId, LocalDate.now().minusMonths(3), "30000")
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.errorCode").value("RULE_VIOLATION"))
                .andExpect(jsonPath("$.details[0]", startsWith("POLICY_NOT_ACTIVE")))
                .andExpect(jsonPath("$.correlationId").exists());
    }

    // ---------------------------------------------------------------- TC-03-03

    @Test
    void tc03_claimAboveRemainingCoverageIsNotCreated() throws Exception {
        Long policyId = activePolicy("HEALTH", "100000");
        long before = claimRepository.count();

        fileClaim(holder1, policyId, LocalDate.now().minusDays(2), "150000")
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.details[0]", startsWith("COVERAGE_EXCEEDED")));

        assertThat(claimRepository.count()).isEqualTo(before);
    }

    // ---------------------------------------------------------------- TC-03-04

    @Test
    void tc04_officerCannotApproveAbove50000_managerCan() throws Exception {
        Long claimId = submittedClaim("80000");
        action(officer1, claimId, "review").andExpect(status().isOk());

        action(officer2, claimId, "approve")
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorCode").value("APPROVAL_DENIED"))
                .andExpect(jsonPath("$.message", containsString("CLAIMS_MANAGER")));

        getClaim(claimId).andExpect(jsonPath("$.status").value("UNDER_REVIEW"));

        action(manager1, claimId, "approve")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"))
                .andExpect(jsonPath("$.approvedBy").value("manager1"));
    }

    // ---------------------------------------------------------------- TC-03-05

    @Test
    void tc05_reviewerCannotGiveFinalApproval_andAttemptIsAudited() throws Exception {
        Long claimId = submittedClaim("30000");
        action(officer1, claimId, "review").andExpect(status().isOk());

        action(officer1, claimId, "approve")
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message", containsString("reviewer")));

        // denied attempt is in the audit trail even though the action failed
        mockMvc.perform(get("/api/v1/audit/claims/{id}/trail", claimId).header(AUTH, auditor1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].action", hasItem("SOD_VIOLATION_DENIED")));

        getClaim(claimId).andExpect(jsonPath("$.status").value("UNDER_REVIEW"));

        // a different officer can approve it
        action(officer2, claimId, "approve")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));
    }

    // ---------------------------------------------------------------- TC-03-06

    @Test
    void tc06_exeFileIsRejectedWith415() throws Exception {
        Long claimId = submittedClaim("10000");
        var exe = new MockMultipartFile("file", "virus.exe", "application/octet-stream", new byte[100]);

        mockMvc.perform(multipart("/api/v1/claims/{id}/documents", claimId).file(exe).header(AUTH, holder1))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.errorCode").value("INVALID_FILE"));
    }

    @Test
    void tc06_fileAboveSizeLimitIsRejectedWith400() throws Exception {
        Long claimId = submittedClaim("10000");
        var big = new MockMultipartFile("file", "big.pdf", "application/pdf", new byte[3 * 1024 * 1024]);

        mockMvc.perform(multipart("/api/v1/claims/{id}/documents", claimId).file(big).header(AUTH, holder1))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("INVALID_FILE"));
    }

    @Test
    void tc06_validPdfIsStored() throws Exception {
        Long claimId = submittedClaim("10000");
        var pdf = new MockMultipartFile("file", "bill.pdf", "application/pdf", "%PDF-1.4 test".getBytes());

        mockMvc.perform(multipart("/api/v1/claims/{id}/documents", claimId).file(pdf).header(AUTH, holder1))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.fileName").value("bill.pdf"))
                .andExpect(jsonPath("$.claimId").value(claimId));
    }

    // ---------------------------------------------------------------- TC-03-07

    @Test
    void tc07_claimsSummaryForAuditor() throws Exception {
        submittedClaim("12345");

        mockMvc.perform(get("/api/v1/reports/claims-summary").header(AUTH, auditor1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rows", not(empty())))
                .andExpect(jsonPath("$.totalClaims", greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.rows[*].policyType", hasItem("MOTOR")));
    }

    @Test
    void tc07_policyHolderCannotSeeReport() throws Exception {
        mockMvc.perform(get("/api/v1/reports/claims-summary").header(AUTH, holder1))
                .andExpect(status().isForbidden());
    }

    // ---------------------------------------------------------------- settlement + Envers audit

    @Test
    void settlementReducesCoverage_andEnversRecordsWhoChangedIt() throws Exception {
        Long policyId = activePolicy("MOTOR", "500000");
        Long claimId = idOf(fileClaim(holder1, policyId, LocalDate.now().minusDays(1), "30000")
                .andExpect(status().isCreated()));

        action(officer1, claimId, "review").andExpect(status().isOk());
        action(officer2, claimId, "approve").andExpect(status().isOk());
        action(manager1, claimId, "settle")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SETTLED"));

        JsonNode policy = json(mockMvc.perform(get("/api/v1/policies/{id}", policyId).header(AUTH, officer1))
                .andExpect(status().isOk()).andReturn());
        assertThat(policy.get("remainingCoverage").decimalValue()).isEqualByComparingTo("470000");

        mockMvc.perform(get("/api/v1/audit/claims/{id}/history", claimId).header(AUTH, auditor1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].status", hasItems("SUBMITTED", "UNDER_REVIEW", "APPROVED", "SETTLED")))
                .andExpect(jsonPath("$[*].changedBy", hasItems("holder1", "officer1", "officer2", "manager1")));
    }

    // ---------------------------------------------------------------- extra checks

    @Test
    void duplicateClaimForSameIncidentIsFlagged() throws Exception {
        Long policyId = activePolicy("MOTOR", "500000");
        LocalDate incident = LocalDate.now().minusDays(3);

        fileClaim(holder1, policyId, incident, "1000").andExpect(jsonPath("$.duplicateFlag").value(false));
        fileClaim(holder1, policyId, incident, "1000")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.duplicateFlag").value(true));
    }

    @Test
    void approvingASubmittedClaimIsAConflict() throws Exception {
        Long claimId = submittedClaim("1000");
        action(officer2, claimId, "approve")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("INVALID_STATUS_TRANSITION"));
    }

    @Test
    void holderCannotClaimOnSomeoneElsesPolicy() throws Exception {
        Long policyId = activePolicy("MOTOR", "500000"); // belongs to holder1 (Ravi)
        fileClaim(holder2, policyId, LocalDate.now().minusDays(1), "1000")
                .andExpect(status().isForbidden());
    }

    @Test
    void sensitiveFieldsAreMasked() throws Exception {
        mockMvc.perform(get("/api/v1/policy-holders/{id}", raviHolderId).header(AUTH, officer1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nationalId").value("******234F"))
                .andExpect(jsonPath("$.phone").value("******3210"));
    }

    @Test
    void invalidAmountFailsValidation() throws Exception {
        Long policyId = activePolicy("MOTOR", "500000");
        fileClaim(holder1, policyId, LocalDate.now().minusDays(1), "-5")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("VALIDATION_FAILED"));
    }

    @Test
    void requestWithoutTokenIs401() throws Exception {
        mockMvc.perform(get("/api/v1/claims/1"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.errorCode").value("UNAUTHORIZED"));
    }

    @Test
    void wrongPasswordIs401() throws Exception {
        mockMvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"officer1\",\"password\":\"wrong\"}"))
                .andExpect(status().isUnauthorized());
    }

    // ================================================================ helpers

    private String token(String username) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"Password@123\"}"))
                .andExpect(status().isOk())
                .andReturn();
        return "Bearer " + json(result).get("token").asText();
    }

    private Long activePolicy(String type, String coverage) throws Exception {
        return createPolicy(type, coverage, LocalDate.now().minusMonths(6), LocalDate.now().plusMonths(6));
    }

    private Long createPolicy(String type, String coverage, LocalDate start, LocalDate end) throws Exception {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("holderId", raviHolderId);
        body.put("policyType", type);
        body.put("coverageAmount", coverage);
        body.put("premium", "5000");
        body.put("startDate", start.toString());
        body.put("endDate", end.toString());
        return idOf(mockMvc.perform(post("/api/v1/policies").header(AUTH, officer1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isCreated()));
    }

    private ResultActions fileClaim(String token, Long policyId, LocalDate incident, String amount) throws Exception {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("policyId", policyId);
        body.put("incidentDate", incident.toString());
        body.put("claimedAmount", amount);
        body.put("description", "Test incident");
        return mockMvc.perform(post("/api/v1/claims").header(AUTH, token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)));
    }

    /** Creates a fresh policy and a SUBMITTED claim on it; returns the claim id. */
    private Long submittedClaim(String amount) throws Exception {
        Long policyId = activePolicy("MOTOR", "500000");
        return idOf(fileClaim(holder1, policyId, LocalDate.now().minusDays(1), amount)
                .andExpect(status().isCreated()));
    }

    private ResultActions action(String token, Long claimId, String action) throws Exception {
        return mockMvc.perform(post("/api/v1/claims/{id}/" + action, claimId).header(AUTH, token));
    }

    private ResultActions getClaim(Long claimId) throws Exception {
        return mockMvc.perform(get("/api/v1/claims/{id}", claimId).header(AUTH, officer1));
    }

    private Long idOf(ResultActions actions) throws Exception {
        return json(actions.andReturn()).get("id").asLong();
    }

    private JsonNode json(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }
}
