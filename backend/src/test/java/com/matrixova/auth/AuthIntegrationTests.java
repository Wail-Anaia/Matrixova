package com.matrixova.auth;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.matrixova.auth.dto.LoginRequest;
import com.matrixova.auth.dto.RefreshTokenRequest;
import com.matrixova.auth.dto.RegisterRequest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    @DisplayName("Should successfully register a new user and organization")
    void shouldRegisterNewUserAndOrganization() throws Exception {
        RegisterRequest request = RegisterRequest.builder()
            .firstName("Sarah")
            .lastName("Connor")
            .email("sarah.connor@testgym.com")
            .password("SecureP@ss123!")
            .organizationName("Cyberdyne Fitness")
            .organizationSlug("cyberdyne-fitness")
            .currency("USD")
            .timezone("America/New_York")
            .build();

        mockMvc.perform(post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.success", is(true)))
            .andExpect(jsonPath("$.data.accessToken", notNullValue()))
            .andExpect(jsonPath("$.data.refreshToken", notNullValue()))
            .andExpect(jsonPath("$.data.user.email", is("sarah.connor@testgym.com")))
            .andExpect(jsonPath("$.data.activeOrganization.name", is("Cyberdyne Fitness")))
            .andExpect(jsonPath("$.data.memberships", hasSize(1)))
            .andExpect(jsonPath("$.data.memberships[0].owner", is(true)));
    }

    @Test
    @DisplayName("Should authenticate user and prevent account enumeration on invalid credentials")
    void shouldAuthenticateAndPreventAccountEnumeration() throws Exception {
        // Register
        RegisterRequest register = RegisterRequest.builder()
            .firstName("John")
            .lastName("Wick")
            .email("john.wick@continental.com")
            .password("Continental123!")
            .organizationName("Continental Dojo")
            .build();

        mockMvc.perform(post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(register)))
            .andExpect(status().isCreated());

        // Login with correct password
        LoginRequest validLogin = LoginRequest.builder()
            .email("john.wick@continental.com")
            .password("Continental123!")
            .build();

        mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(validLogin)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.accessToken", notNullValue()))
            .andExpect(jsonPath("$.data.refreshToken", notNullValue()));

        // Login with incorrect password -> generic message
        LoginRequest invalidPassword = LoginRequest.builder()
            .email("john.wick@continental.com")
            .password("WrongPassword123!")
            .build();

        mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(invalidPassword)))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.code", is("INVALID_CREDENTIALS")))
            .andExpect(jsonPath("$.message", is("Invalid email or password")));

        // Login with non-existent email -> identical generic error message (no account enumeration)
        LoginRequest nonExistentEmail = LoginRequest.builder()
            .email("non.existent.user@unknown.com")
            .password("RandomPassword123!")
            .build();

        mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(nonExistentEmail)))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.code", is("INVALID_CREDENTIALS")))
            .andExpect(jsonPath("$.message", is("Invalid email or password")));
    }

    @Test
    @DisplayName("Should rotate refresh tokens and detect token breach reuse")
    void shouldRotateRefreshTokensAndDetectBreach() throws Exception {
        // 1. Register
        RegisterRequest register = RegisterRequest.builder()
            .firstName("Bruce")
            .lastName("Wayne")
            .email("bruce.wayne@waynecorp.com")
            .password("BatCave2026!")
            .organizationName("Wayne Martial Arts")
            .build();

        MvcResult regResult = mockMvc.perform(post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(register)))
            .andExpect(status().isCreated())
            .andReturn();

        String rawResponse = regResult.getResponse().getContentAsString();
        String initialRefreshToken = objectMapper.readTree(rawResponse).path("data").path("refreshToken").asText();

        // 2. Rotate Refresh Token (1st time -> valid)
        RefreshTokenRequest refreshReq = RefreshTokenRequest.builder()
            .refreshToken(initialRefreshToken)
            .build();

        MvcResult rotateResult = mockMvc.perform(post("/api/v1/auth/refresh-token")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(refreshReq)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.accessToken", notNullValue()))
            .andExpect(jsonPath("$.data.refreshToken", notNullValue()))
            .andReturn();

        String rotatedRefreshToken = objectMapper.readTree(rotateResult.getResponse().getContentAsString())
            .path("data").path("refreshToken").asText();

        // 3. Attempt to reuse initial token (BREACH DETECTED -> family revoked)
        mockMvc.perform(post("/api/v1/auth/refresh-token")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(refreshReq)))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.code", is("TOKEN_COMPROMISED")));

        // 4. Verify that the rotated token is now also invalid because entire family was revoked
        RefreshTokenRequest secondRefreshReq = RefreshTokenRequest.builder()
            .refreshToken(rotatedRefreshToken)
            .build();

        mockMvc.perform(post("/api/v1/auth/refresh-token")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(secondRefreshReq)))
            .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("REFRESH TOKEN CONCURRENCY: Concurrent rotation attempts on the exact same token must allow at most one rotation")
    void shouldHandleConcurrentRefreshTokenRotation() throws Exception {
        RegisterRequest register = RegisterRequest.builder()
            .firstName("Barry")
            .lastName("Allen")
            .email("barry.allen@speedforce.com")
            .password("SpeedForce2026!")
            .organizationName("Central City Athletics")
            .build();

        MvcResult regResult = mockMvc.perform(post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(register)))
            .andExpect(status().isCreated())
            .andReturn();

        String refreshToken = objectMapper.readTree(regResult.getResponse().getContentAsString())
            .path("data").path("refreshToken").asText();

        RefreshTokenRequest request = RefreshTokenRequest.builder()
            .refreshToken(refreshToken)
            .build();
        String jsonPayload = objectMapper.writeValueAsString(request);

        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failureCount = new AtomicInteger(0);

        CompletableFuture<Void> call1 = CompletableFuture.runAsync(() -> {
            try {
                int status = mockMvc.perform(post("/api/v1/auth/refresh-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonPayload))
                    .andReturn().getResponse().getStatus();
                if (status == 200) successCount.incrementAndGet();
                else failureCount.incrementAndGet();
            } catch (Exception e) {
                failureCount.incrementAndGet();
            }
        });

        CompletableFuture<Void> call2 = CompletableFuture.runAsync(() -> {
            try {
                int status = mockMvc.perform(post("/api/v1/auth/refresh-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonPayload))
                    .andReturn().getResponse().getStatus();
                if (status == 200) successCount.incrementAndGet();
                else failureCount.incrementAndGet();
            } catch (Exception e) {
                failureCount.incrementAndGet();
            }
        });

        CompletableFuture.allOf(call1, call2).join();

        // Exactly one rotation succeeds, and the other is rejected or triggers breach detection
        assertThat("Exactly one rotation must succeed", successCount.get(), is(1));
        assertThat("The concurrent rotation must fail", failureCount.get(), is(1));
    }

    @Test
    @DisplayName("Should successfully logout and reject subsequent refresh with revoked token")
    void shouldLogoutAndRejectRevokedToken() throws Exception {
        RegisterRequest register = RegisterRequest.builder()
            .firstName("Clark")
            .lastName("Kent")
            .email("clark.kent@dailyplanet.com")
            .password("KryptonShield123!")
            .organizationName("Metropolis Gym")
            .build();

        MvcResult regResult = mockMvc.perform(post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(register)))
            .andExpect(status().isCreated())
            .andReturn();

        String refreshToken = objectMapper.readTree(regResult.getResponse().getContentAsString())
            .path("data").path("refreshToken").asText();

        RefreshTokenRequest req = RefreshTokenRequest.builder().refreshToken(refreshToken).build();

        // Logout
        mockMvc.perform(post("/api/v1/auth/logout")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
            .andExpect(status().isOk());

        // Refresh with logged out token -> must fail
        mockMvc.perform(post("/api/v1/auth/refresh-token")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
            .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Should retrieve current authenticated user context with valid Bearer token")
    void shouldGetCurrentUserContext() throws Exception {
        RegisterRequest register = RegisterRequest.builder()
            .firstName("Diana")
            .lastName("Prince")
            .email("diana@themyscira.com")
            .password("AmazonShield123!")
            .organizationName("Themyscira Training")
            .build();

        MvcResult regResult = mockMvc.perform(post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(register)))
            .andExpect(status().isCreated())
            .andReturn();

        String accessToken = objectMapper.readTree(regResult.getResponse().getContentAsString())
            .path("data").path("accessToken").asText();

        mockMvc.perform(get("/api/v1/auth/me")
                .header("Authorization", "Bearer " + accessToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.user.email", is("diana@themyscira.com")))
            .andExpect(jsonPath("$.data.activeOrganization.name", is("Themyscira Training")));
    }
}
