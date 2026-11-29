package com.certiverify.certificate;

import com.certiverify.certificate.client.VerificationClient;
import com.certiverify.certificate.repository.CertificateRepository;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** PostgreSQL (certiverify_certificate_test) + internal key + roles. Verification Service is mocked. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CertificateApiIntegrationTest {

    @Autowired
    private MockMvc mvc;
    @Autowired
    private CertificateRepository repository;
    @MockitoBean
    private VerificationClient verificationClient;
    @Value("${security.jwt.secret}")
    private String secret;
    @Value("${internal.service-key}")
    private String internalKey;

    private static final String ISSUE = "{\"applicationId\":500,\"institutionId\":10,\"institutionName\":\"KLU\","
            + "\"recipientName\":\"Mahi\",\"certificateTitle\":\"B.Tech\",\"achievement\":\"CSE\","
            + "\"achievementDate\":\"2026-05-30\"}";

    @BeforeEach
    void clean() {
        repository.deleteAll();
    }

    private String token(long id, String role) {
        return "Bearer " + Jwts.builder().subject(String.valueOf(id)).claim("email", "x@x.com")
                .claim("name", "KLU").claim("role", role).issuedAt(new Date())
                .expiration(Date.from(Instant.now().plusSeconds(600)))
                .signWith(Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8))).compact();
    }

    @Test
    void issueNeedsInternalKeyAndIsNotDuplicated() throws Exception {
        mvc.perform(post("/internal/certificates/issue").contentType(MediaType.APPLICATION_JSON).content(ISSUE))
                .andExpect(status().isForbidden());
        mvc.perform(post("/internal/certificates/issue").header("X-Internal-Key", "wrong")
                        .contentType(MediaType.APPLICATION_JSON).content(ISSUE))
                .andExpect(status().isForbidden());

        String first = mvc.perform(post("/internal/certificates/issue").header("X-Internal-Key", internalKey)
                        .contentType(MediaType.APPLICATION_JSON).content(ISSUE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andReturn().getResponse().getContentAsString();
        String second = mvc.perform(post("/internal/certificates/issue").header("X-Internal-Key", internalKey)
                        .contentType(MediaType.APPLICATION_JSON).content(ISSUE))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        assertThat(repository.count()).isEqualTo(1);
        assertThat(second).contains(repository.findAll().get(0).getCertificateId());
        assertThat(first).contains(repository.findAll().get(0).getCertificateId());
    }

    @Test
    void ownershipRolesQrAndRevoke() throws Exception {
        mvc.perform(post("/internal/certificates/issue").header("X-Internal-Key", internalKey)
                .contentType(MediaType.APPLICATION_JSON).content(ISSUE)).andExpect(status().isOk());
        String id = repository.findAll().get(0).getCertificateId();

        mvc.perform(get("/certificates/" + id).header("Authorization", token(10, "INSTITUTION")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.signatureAlgorithm").value("Ed25519"));
        mvc.perform(get("/certificates/" + id).header("Authorization", token(11, "INSTITUTION")))
                .andExpect(status().isNotFound());
        mvc.perform(get("/certificates/" + id + "/qr").header("Authorization", token(10, "INSTITUTION")))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_PNG));
        mvc.perform(get("/certificates/my").header("Authorization", token(11, "INSTITUTION")))
                .andExpect(jsonPath("$.totalElements").value(0));

        mvc.perform(post("/certificates/" + id + "/revoke").header("Authorization", token(10, "INSTITUTION"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"x\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/certificates/" + id + "/revoke").header("Authorization", token(1, "ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"Issued by mistake\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REVOKED"));
        mvc.perform(get("/certificates/" + id)).andExpect(status().isUnauthorized());
    }
}
