package com.ventureseed.auth;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class AuthIntegrationTest {
    @Autowired
    MockMvc mvc;

    @Autowired
    ObjectMapper mapper;

    @Autowired
    AuthService service;

    @Test
    void registrationLoginAndRoleDenialWork() throws Exception {
        String email = "user-" + System.nanoTime() + "@example.test";
        String registerJson = """
                {"name":"Test User","email":"%s","password":"Password123!","role":"CONTRIBUTOR"}
                """.formatted(email);

        mvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerJson))
                .andExpect(status().isOk());

        String loginJson = """
                {"email":"%s","password":"Password123!"}
                """.formatted(email);
        String body = mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        String token = mapper.readTree(body).get("accessToken").asText();
        mvc.perform(get("/api/admin/users")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }

    @Test
    void publicRegistrationCannotCreateAdmin() throws Exception {
        String registerJson = """
                {"name":"Bad Admin","email":"admin-%s@example.test","password":"Password123!","role":"ADMIN"}
                """.formatted(System.nanoTime());

        mvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerJson))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminEndpointRejectsMissingBearerToken() throws Exception {
        mvc.perform(get("/api/admin/users"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void loginRejectsWrongPassword() throws Exception {
        String email = "login-" + System.nanoTime() + "@example.test";
        String registerJson = """
                {"name":"Login Test","email":"%s","password":"CorrectPassword1!","role":"CONTRIBUTOR"}
                """.formatted(email);
        mvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerJson))
                .andExpect(status().isOk());

        String wrongLogin = """
                {"email":"%s","password":"WrongPassword1!"}
                """.formatted(email);
        mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(wrongLogin))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void duplicateEmailIsRejected() throws Exception {
        String email = "duplicate-" + System.nanoTime() + "@example.test";
        String registerJson = """
                {"name":"First User","email":"%s","password":"Password123!","role":"CREATOR"}
                """.formatted(email);
        mvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerJson))
                .andExpect(status().isOk());
        mvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerJson))
                .andExpect(status().isConflict());
    }    @Test
    void contributorCanDeactivateAndReactivateTheirExistingProfile() throws Exception {
        String email = "self-deactivate-" + System.nanoTime() + "@example.test";
        String registerJson = """
                {"name":"Self Service User","email":"%s","password":"Password123!","role":"CONTRIBUTOR"}
                """.formatted(email);
        mvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerJson))
                .andExpect(status().isOk());

        String loginJson = """
                {"email":"%s","password":"Password123!"}
                """.formatted(email);
        String loginBody = mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        JsonNode login = mapper.readTree(loginBody);
        String token = login.get("accessToken").asText();
        long userId = login.get("userId").asLong();

        mvc.perform(delete("/api/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
        String activeStatus = mvc.perform(get("/internal/auth/users/" + userId + "/active")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        org.junit.jupiter.api.Assertions.assertEquals("false", activeStatus);
        mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson))
                .andExpect(status().isUnauthorized());

        mvc.perform(post("/api/auth/reactivate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson))
                .andExpect(status().isOk());
        mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson))
                .andExpect(status().isOk());
    }

    @Test
    void selfDeactivationRequiresBearerToken() throws Exception {
        mvc.perform(delete("/api/auth/me")).andExpect(status().isUnauthorized());
    }    @Test
    void accountDeactivatedByAdminCannotSelfReactivate() throws Exception {
        String email = "admin-deactivated-" + System.nanoTime() + "@example.test";
        String registerJson = """
                {"name":"Disabled User","email":"%s","password":"Password123!","role":"CREATOR"}
                """.formatted(email);
        String response = mvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerJson))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        long userId = mapper.readTree(response).get("userId").asLong();
        service.deactivate(userId);

        mvc.perform(post("/api/auth/reactivate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"%s","password":"Password123!"}
                                """.formatted(email)))
                .andExpect(status().isForbidden());
    }
}