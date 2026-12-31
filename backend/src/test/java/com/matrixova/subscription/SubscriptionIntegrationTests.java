package com.matrixova.subscription;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.matrixova.customer.dto.CreateCustomerRequest;
import com.matrixova.plan.domain.BillingCycle;
import com.matrixova.plan.dto.CreatePlanRequest;
import com.matrixova.plan.dto.PlanFeatureDto;
import com.matrixova.subscription.domain.SubscriptionStatus;
import com.matrixova.subscription.dto.CancelSubscriptionRequest;
import com.matrixova.subscription.dto.CreateSubscriptionRequest;
import com.matrixova.subscription.dto.PauseSubscriptionRequest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public class SubscriptionIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private String registerTenant(String firstName, String lastName, String email, String orgName, String orgSlug) throws Exception {
        Map<String, Object> regReq = Map.of(
            "firstName", firstName,
            "lastName", lastName,
            "email", email,
            "password", "AdminPassword123!",
            "organizationName", orgName,
            "organizationSlug", orgSlug
        );

        MvcResult result = mockMvc.perform(post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(regReq)))
            .andExpect(status().isCreated())
            .andReturn();

        JsonNode root = objectMapper.readTree(result.getResponse().getContentAsString());
        return root.path("data").path("accessToken").asText();
    }

    private UUID createPlan(String token, String name, String code, BigDecimal price, int durationDays, int maxFreezes, int maxFreezeDays) throws Exception {
        CreatePlanRequest req = CreatePlanRequest.builder()
            .name(name)
            .code(code)
            .description("Commercial membership plan")
            .billingCycle(BillingCycle.MONTHLY)
            .intervalCount(1)
            .durationDays(durationDays)
            .price(price)
            .currency("USD")
            .gracePeriodDays(3)
            .maxFreezesAllowed(maxFreezes)
            .maxFreezeDaysTotal(maxFreezeDays)
            .features(List.of(
                PlanFeatureDto.builder().featureName("All Gym Equipment").isIncluded(true).displayOrder(1).build(),
                PlanFeatureDto.builder().featureName("Sauna & Pool").isIncluded(true).displayOrder(2).build()
            ))
            .build();

        MvcResult result = mockMvc.perform(post("/api/v1/plans")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.data.code", is(code.toUpperCase())))
            .andReturn();

        JsonNode root = objectMapper.readTree(result.getResponse().getContentAsString());
        return UUID.fromString(root.path("data").path("id").asText());
    }

    private UUID createCustomer(String token, String firstName, String lastName, String email) throws Exception {
        CreateCustomerRequest req = CreateCustomerRequest.builder()
            .firstName(firstName)
            .lastName(lastName)
            .email(email)
            .phone("+15551234567")
            .build();

        MvcResult result = mockMvc.perform(post("/api/v1/customers")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
            .andExpect(status().isCreated())
            .andReturn();

        JsonNode root = objectMapper.readTree(result.getResponse().getContentAsString());
        return UUID.fromString(root.path("data").path("id").asText());
    }

    @Test
    @DisplayName("Should create plan, create subscription with price snapshot, and verify inclusive dates and numbering")
    void shouldCreatePlanAndSubscriptionWithSnapshots() throws Exception {
        String token = registerTenant("Alexander", "Great", "alex@macedon.com", "Macedon Box", "macedon-box");

        UUID planId = createPlan(token, "Gold Unlimited", "GOLD_UNL", new BigDecimal("99.00"), 30, 2, 30);
        UUID customerId = createCustomer(token, "Ptolemy", "Soter", "ptolemy@macedon.com");

        LocalDate startDate = LocalDate.of(2026, 9, 1);
        CreateSubscriptionRequest subReq = CreateSubscriptionRequest.builder()
            .customerId(customerId)
            .planId(planId)
            .startDate(startDate)
            .autoRenew(true)
            .immediateActivation(true)
            .build();

        MvcResult result = mockMvc.perform(post("/api/v1/subscriptions")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(subReq)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.data.subscriptionNumber", startsWith("SUB-")))
            .andExpect(jsonPath("$.data.status", is("ACTIVE")))
            .andExpect(jsonPath("$.data.price", is(99.00)))
            .andExpect(jsonPath("$.data.currency", is("USD")))
            .andExpect(jsonPath("$.data.autoRenew", is(true)))
            .andExpect(jsonPath("$.data.startDate", is("2026-09-01")))
            .andExpect(jsonPath("$.data.endDate", is("2026-09-30"))) // 1 month inclusive
            .andExpect(jsonPath("$.data.nextBillingDate", is("2026-10-01")))
            .andExpect(jsonPath("$.data.gracePeriodEndDate", is("2026-10-03"))) // +3 days
            .andExpect(jsonPath("$.data.history", hasSize(1)))
            .andReturn();

        JsonNode root = objectMapper.readTree(result.getResponse().getContentAsString());
        UUID subscriptionId = UUID.fromString(root.path("data").path("id").asText());

        // Verify retrieval
        mockMvc.perform(get("/api/v1/subscriptions/" + subscriptionId)
                .header("Authorization", "Bearer " + token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.customerName", is("Ptolemy Soter")))
            .andExpect(jsonPath("$.data.planName", is("Gold Unlimited")));
    }

    @Test
    @DisplayName("Should pause subscription with date extension, respect freeze quotas, and resume idempotently")
    void shouldPauseExtendAndResumeSubscription() throws Exception {
        String token = registerTenant("Leonidas", "King", "leonidas@sparta.com", "Spartan Gym", "spartan-gym");

        UUID planId = createPlan(token, "Warrior Plan", "WARRIOR", new BigDecimal("75.00"), 30, 1, 15);
        UUID customerId = createCustomer(token, "Dilios", "Speaker", "dilios@sparta.com");

        LocalDate startDate = LocalDate.of(2026, 9, 1);
        CreateSubscriptionRequest subReq = CreateSubscriptionRequest.builder()
            .customerId(customerId)
            .planId(planId)
            .startDate(startDate)
            .build();

        MvcResult createRes = mockMvc.perform(post("/api/v1/subscriptions")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(subReq)))
            .andExpect(status().isCreated())
            .andReturn();

        UUID subId = UUID.fromString(objectMapper.readTree(createRes.getResponse().getContentAsString()).path("data").path("id").asText());

        // 1. Pause for 7 days (Sep 10 to Sep 16)
        PauseSubscriptionRequest pauseReq = PauseSubscriptionRequest.builder()
            .freezeStartDate(LocalDate.of(2026, 9, 10))
            .freezeEndDate(LocalDate.of(2026, 9, 16))
            .reason("Shoulder recovery")
            .build();

        mockMvc.perform(post("/api/v1/subscriptions/" + subId + "/pause")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(pauseReq)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.status", is("PAUSED")))
            .andExpect(jsonPath("$.data.freezeCountUsed", is(1)))
            .andExpect(jsonPath("$.data.freezeDaysUsed", is(7)))
            .andExpect(jsonPath("$.data.endDate", is("2026-10-07"))) // 30 + 7 days = Sep 30 + 7 = Oct 7
            .andExpect(jsonPath("$.data.freezes", hasSize(1)));

        // 2. Attempt second freeze (plan maxFreezesAllowed = 1) -> Should be rejected with 400
        PauseSubscriptionRequest secondPause = PauseSubscriptionRequest.builder()
            .freezeStartDate(LocalDate.of(2026, 9, 20))
            .freezeEndDate(LocalDate.of(2026, 9, 25))
            .build();

        mockMvc.perform(post("/api/v1/subscriptions/" + subId + "/pause")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(secondPause)))
            .andExpect(status().isBadRequest());

        // 3. Resume subscription
        mockMvc.perform(post("/api/v1/subscriptions/" + subId + "/resume")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("reason", "Ready to train"))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.status", is("ACTIVE")));

        // 4. Calling resume again (already ACTIVE) -> Idempotent no-op
        mockMvc.perform(post("/api/v1/subscriptions/" + subId + "/resume")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("reason", "Duplicate click"))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.status", is("ACTIVE")));
    }

    @Test
    @DisplayName("Should cancel subscription and reject illegal state transitions")
    void shouldCancelSubscriptionAndRejectIllegalTransitions() throws Exception {
        String token = registerTenant("Pericles", "Leader", "pericles@athens.com", "Athens Boxing", "athens-box");

        UUID planId = createPlan(token, "Standard Box", "STD_BOX", new BigDecimal("50.00"), 30, 2, 20);
        UUID customerId = createCustomer(token, "Socrates", "Philosopher", "socrates@athens.com");

        CreateSubscriptionRequest subReq = CreateSubscriptionRequest.builder()
            .customerId(customerId)
            .planId(planId)
            .build();

        MvcResult createRes = mockMvc.perform(post("/api/v1/subscriptions")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(subReq)))
            .andExpect(status().isCreated())
            .andReturn();

        UUID subId = UUID.fromString(objectMapper.readTree(createRes.getResponse().getContentAsString()).path("data").path("id").asText());

        // Cancel subscription
        CancelSubscriptionRequest cancelReq = CancelSubscriptionRequest.builder()
            .cancellationReason("Relocated to Corinth")
            .immediate(true)
            .build();

        mockMvc.perform(post("/api/v1/subscriptions/" + subId + "/cancel")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(cancelReq)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.status", is("CANCELLED")))
            .andExpect(jsonPath("$.data.cancellationReason", is("Relocated to Corinth")));

        // Attempt to pause a CANCELLED subscription -> Illegal transition (400)
        PauseSubscriptionRequest pauseReq = PauseSubscriptionRequest.builder()
            .freezeStartDate(LocalDate.now())
            .freezeEndDate(LocalDate.now().plusDays(5))
            .build();

        mockMvc.perform(post("/api/v1/subscriptions/" + subId + "/pause")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(pauseReq)))
            .andExpect(status().isBadRequest());

        // Attempt to resume a CANCELLED subscription -> Illegal transition (400)
        mockMvc.perform(post("/api/v1/subscriptions/" + subId + "/resume")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("reason", "Resume attempt"))))
            .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Should enforce strict multi-tenant isolation on plans and subscriptions")
    void shouldEnforceMultiTenantIsolation() throws Exception {
        String tokenA = registerTenant("Themistocles", "Naval", "themistocles@athens.com", "Athens Trireme", "athens-trireme");
        String tokenB = registerTenant("Xerxes", "King", "xerxes@persia.com", "Persia Fitness", "persia-fit");

        UUID planA = createPlan(tokenA, "Naval Plan", "NAV_PLAN", new BigDecimal("60.00"), 30, 1, 10);
        UUID custA = createCustomer(tokenA, "Nearchus", "Sailor", "nearchus@athens.com");

        CreateSubscriptionRequest subReqA = CreateSubscriptionRequest.builder()
            .customerId(custA)
            .planId(planA)
            .build();

        MvcResult subResA = mockMvc.perform(post("/api/v1/subscriptions")
                .header("Authorization", "Bearer " + tokenA)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(subReqA)))
            .andExpect(status().isCreated())
            .andReturn();

        UUID subIdA = UUID.fromString(objectMapper.readTree(subResA.getResponse().getContentAsString()).path("data").path("id").asText());

        // 1. Tenant B cannot get Tenant A plan
        mockMvc.perform(get("/api/v1/plans/" + planA)
                .header("Authorization", "Bearer " + tokenB))
            .andExpect(status().isNotFound());

        // 2. Tenant B cannot get Tenant A subscription
        mockMvc.perform(get("/api/v1/subscriptions/" + subIdA)
                .header("Authorization", "Bearer " + tokenB))
            .andExpect(status().isNotFound());

        // 3. Tenant B cannot pause Tenant A subscription
        PauseSubscriptionRequest pause = PauseSubscriptionRequest.builder()
            .freezeStartDate(LocalDate.now())
            .freezeEndDate(LocalDate.now().plusDays(3))
            .build();

        mockMvc.perform(post("/api/v1/subscriptions/" + subIdA + "/pause")
                .header("Authorization", "Bearer " + tokenB)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(pause)))
            .andExpect(status().isNotFound());

        // 4. Tenant B cannot cancel Tenant A subscription
        mockMvc.perform(post("/api/v1/subscriptions/" + subIdA + "/cancel")
                .header("Authorization", "Bearer " + tokenB)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("cancellationReason", "Hacked"))))
            .andExpect(status().isNotFound());
    }
}
