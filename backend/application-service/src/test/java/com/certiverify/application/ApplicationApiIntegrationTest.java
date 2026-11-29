package com.certiverify.application;

import com.certiverify.application.client.CertificateClient;
import com.certiverify.application.client.CertificateClient.IssuedCertificate;
import com.certiverify.application.repository.ApplicationRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** API + PostgreSQL (certiverify_application_test) + security. The Certificate Service is mocked. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ApplicationApiIntegrationTest {

    @Autowired
    private MockMvc mvc;
    @Autowired
    private ApplicationRepository repository;
    @Autowired
    private ObjectMapper mapper;
    @MockitoBean
    private CertificateClient certificateClient;
    @Value("${security.jwt.secret}")
    private String secret;
    @Value("${internal.service-key}")
    private String internalKey;

    private static final String BODY = "{\"recipientName\":\"Mahi\",\"certificateTitle\":\"B.Tech\","
            + "\"achievement\":\"Cyber Security\",\"achievementDate\":\"2026-05-30\"}";

    @BeforeEach
    void clean() {
        repository.deleteAll();
    }

    private String token(long id, String name, String role) {
        return "Bearer " + Jwts.builder().subject(String.valueOf(id)).claim("email", id + "@x.com")
                .claim("name", name).claim("role", role).issuedAt(new Date())
                .expiration(Date.from(Instant.now().plusSeconds(600)))
                .signWith(Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8))).compact();
    }

    private long submit(String auth) throws Exception {
        String json = mvc.perform(post("/applications").header("Authorization", auth)
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andReturn().getResponse().getContentAsString();
        return mapper.readTree(json).get("id").asLong();
    }

    @Test
    void fullApprovalFlowWithOwnershipAndRoles() throws Exception {
        String inst = token(10, "KL University", "INSTITUTION");
        String other = token(11, "Other Uni", "INSTITUTION");
        String admin = token(1, "Admin", "ADMIN");
        long id = submit(inst);
        assertThat(repository.findById(id)).isPresent();

        mvc.perform(get("/applications/" + id).header("Authorization", other)).andExpect(status().isNotFound());
        mvc.perform(get("/applications").header("Authorization", inst)).andExpect(status().isForbidden());
        mvc.perform(post("/applications/" + id + "/approve").header("Authorization", inst))
                .andExpect(status().isForbidden());
        mvc.perform(get("/applications/my")).andExpect(status().isUnauthorized());

        when(certificateClient.issue(eq(internalKey), any())).thenReturn(
                new IssuedCertificate("CV-0123456789ABCDEF", "ACTIVE", "u", Instant.now()));
        mvc.perform(post("/applications/" + id + "/approve").header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"remarks\":\"OK\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CERTIFICATE_ISSUED"))
                .andExpect(jsonPath("$.certificateId").value("CV-0123456789ABCDEF"));

        mvc.perform(get("/applications/my").header("Authorization", inst))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].status").value("CERTIFICATE_ISSUED"));
        mvc.perform(get("/applications/my").header("Authorization", other))
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void rejectWithoutRemarksIsBadRequestAndAdminCannotSubmit() throws Exception {
        long id = submit(token(10, "KL University", "INSTITUTION"));
        String admin = token(1, "Admin", "ADMIN");
        mvc.perform(post("/applications/" + id + "/reject").header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/applications/" + id + "/reject").header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"remarks\":\"Missing documents\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REJECTED"));
        mvc.perform(post("/applications").header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isForbidden());
    }

    @Test
    void futureDateIsRejected() throws Exception {
        mvc.perform(post("/applications").header("Authorization", token(10, "KLU", "INSTITUTION"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(BODY.replace("2026-05-30", "2999-01-01")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.achievementDate").exists());
    }
}
