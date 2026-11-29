package com.certiverify.auth;

import com.certiverify.auth.repository.UserRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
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

/** Integration test with the real PostgreSQL test database (certiverify_auth_test). */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthApiIntegrationTest {

    @Autowired
    private MockMvc mvc;
    @Autowired
    private ObjectMapper mapper;
    @Autowired
    private UserRepository users;

    @BeforeEach
    void clean() {
        users.findAll().stream().filter(u -> u.getEmail().endsWith("@test.local")).forEach(users::delete);
    }

    private String register(String email) throws Exception {
        // the "role" field is ignored: public registration is always INSTITUTION
        String body = "{\"institutionName\":\"Test Uni\",\"email\":\"" + email
                + "\",\"password\":\"secret123\",\"role\":\"ADMIN\"}";
        mvc.perform(post("/auth/register").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("INSTITUTION"));
        return login(email, "secret123");
    }

    private String login(String email, String password) throws Exception {
        String json = mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        JsonNode node = mapper.readTree(json);
        return node.get("token").asText();
    }

    @Test
    void registerLoginAndMe() throws Exception {
        String token = register("one@test.local");
        mvc.perform(get("/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("one@test.local"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
        assertThat(users.findByEmail("one@test.local").orElseThrow().getPasswordHash()).startsWith("$2");
    }

    @Test
    void duplicateRegistrationIsConflict() throws Exception {
        register("two@test.local");
        mvc.perform(post("/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"institutionName\":\"X\",\"email\":\"two@test.local\",\"password\":\"secret123\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void invalidInputIsBadRequestWithFieldErrors() throws Exception {
        mvc.perform(post("/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"institutionName\":\"\",\"email\":\"not-an-email\",\"password\":\"short\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.email").exists())
                .andExpect(jsonPath("$.fieldErrors.password").exists());
    }

    @Test
    void wrongPasswordIsUnauthorized() throws Exception {
        register("three@test.local");
        mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"three@test.local\",\"password\":\"wrong1234\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void institutionCannotUseAdminApiAndAnonymousIsUnauthorized() throws Exception {
        String token = register("four@test.local");
        mvc.perform(get("/auth/admin/users").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
        mvc.perform(get("/auth/admin/users")).andExpect(status().isUnauthorized());
    }

    @Test
    void seededAdminCanListUsers() throws Exception {
        String adminToken = login("admin@certiverify.local", "Admin@12345");
        mvc.perform(get("/auth/admin/users").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray());
    }
}
