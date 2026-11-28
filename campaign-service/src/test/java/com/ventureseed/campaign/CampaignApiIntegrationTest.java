package com.ventureseed.campaign;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class CampaignApiIntegrationTest {
    private static final String SECRET = "test-only-secret-key-at-least-32-bytes-long";

    @Autowired
    MockMvc mvc;

    @Test
    void creatorCanCreateReadAndCloseCampaign() throws Exception {
        String creatorToken = token("CREATOR", 7L);
        String body = """
                {
                  "title": "Integration Campaign",
                  "description": "Campaign created by the API integration test",
                  "benefit": "Community garden",
                  "targetAmount": 250.00
                }
                """;

        String response = mvc.perform(post("/api/campaigns")
                        .header("Authorization", "Bearer " + creatorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ONGOING"))
                .andReturn().getResponse().getContentAsString();

        long campaignId = new com.fasterxml.jackson.databind.ObjectMapper()
                .readTree(response).get("id").asLong();

        mvc.perform(get("/api/campaigns/" + campaignId)
                        .header("Authorization", "Bearer " + creatorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Integration Campaign"))
                .andExpect(jsonPath("$.targetAmount").value(250.00));

        mvc.perform(delete("/api/campaigns/" + campaignId)
                        .header("Authorization", "Bearer " + creatorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Campaign closed"));
    }

    @Test
    void contributorCannotCreateCampaign() throws Exception {
        String body = """
                {
                  "title": "Should be rejected",
                  "description": "Valid body but insufficient role",
                  "benefit": "None",
                  "targetAmount": 150.00
                }
                """;

        mvc.perform(post("/api/campaigns")
                        .header("Authorization", "Bearer " + token("CONTRIBUTOR", 8L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isForbidden());
    }

    @Test
    void invalidTargetIsRejectedByValidation() throws Exception {
        String body = """
                {
                  "title": "Invalid target",
                  "description": "Target must be positive",
                  "benefit": "None",
                  "targetAmount": 0
                }
                """;

        mvc.perform(post("/api/campaigns")
                        .header("Authorization", "Bearer " + token("CREATOR", 9L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());
    }

    @Test
    void requestWithoutTokenReturns401() throws Exception {
        mvc.perform(get("/api/campaigns"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    private String token(String role, Long userId) {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(userId.toString())
                .claim("role", role)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusSeconds(300)))
                .signWith(Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8)))
                .compact();
    }
}

