package com.certiverify.verification;

import com.certiverify.verification.repository.TrustedCredentialRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** PostgreSQL (certiverify_verification_test) + public/protected/internal access rules. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class VerificationApiIntegrationTest {

    @Autowired
    private MockMvc mvc;
    @Autowired
    private TrustedCredentialRepository credentials;

    @Test
    void publicVerifyNeedsNoLogin() throws Exception {
        mvc.perform(get("/verify/CV-AAAAAAAAAAAAAAAA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("INVALID"))
                .andExpect(jsonPath("$.reason").value("NOT_FOUND"));
    }

    @Test
    void logsNeedAdmin() throws Exception {
        mvc.perform(get("/verifications/logs")).andExpect(status().isUnauthorized());
    }

    @Test
    void internalRegisterNeedsKey() throws Exception {
        mvc.perform(post("/internal/verifications/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"certificateId\":\"CV-AAAAAAAAAAAAAAAA\",\"applicationId\":1,\"recipientName\":\"a\","
                                + "\"institutionName\":\"b\",\"certificateTitle\":\"c\",\"achievement\":\"d\","
                                + "\"achievementDate\":\"2026-01-01\",\"issuedAt\":\"2026-01-01T00:00:00Z\","
                                + "\"issuer\":\"e\",\"signature\":\"f\",\"keyId\":\"g\",\"publicKey\":\"h\"}"))
                .andExpect(status().isForbidden());
        assertThat(credentials.count()).isZero();
    }
}
