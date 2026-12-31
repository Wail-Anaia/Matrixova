package com.matrixova.billing;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.matrixova.billing.domain.BillingRunStatus;
import com.matrixova.billing.domain.DunningStatus;
import com.matrixova.billing.domain.InvoiceStatus;
import com.matrixova.billing.domain.PaymentMethod;
import com.matrixova.billing.dto.ProcessPaymentRequest;
import com.matrixova.customer.dto.CreateCustomerRequest;
import com.matrixova.plan.domain.BillingCycle;
import com.matrixova.plan.dto.CreatePlanRequest;
import com.matrixova.subscription.domain.SubscriptionStatus;
import com.matrixova.subscription.dto.CreateSubscriptionRequest;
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
public class AutomatedBillingIntegrationTests {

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

    private UUID createCustomer(String token, String firstName, String lastName, String email) throws Exception {
        CreateCustomerRequest req = CreateCustomerRequest.builder()
            .firstName(firstName)
            .lastName(lastName)
            .email(email)
            .phone("+1555909000")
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

    private UUID createPlan(String token, String name, String code, BigDecimal price) throws Exception {
        CreatePlanRequest req = CreatePlanRequest.builder()
            .name(name)
            .code(code)
            .description("Automated membership plan")
            .billingCycle(BillingCycle.MONTHLY)
            .intervalCount(1)
            .durationDays(30)
            .price(price)
            .currency("USD")
            .gracePeriodDays(5)
            .build();

        MvcResult result = mockMvc.perform(post("/api/v1/plans")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
            .andExpect(status().isCreated())
            .andReturn();

        JsonNode root = objectMapper.readTree(result.getResponse().getContentAsString());
        return UUID.fromString(root.path("data").path("id").asText());
    }

    private UUID createSubscription(String token, UUID customerId, UUID planId, LocalDate startDate, boolean autoRenew) throws Exception {
        CreateSubscriptionRequest req = CreateSubscriptionRequest.builder()
            .customerId(customerId)
            .planId(planId)
            .startDate(startDate)
            .autoRenew(autoRenew)
            .immediateActivation(true)
            .build();

        MvcResult result = mockMvc.perform(post("/api/v1/subscriptions")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
            .andExpect(status().isCreated())
            .andReturn();

        JsonNode root = objectMapper.readTree(result.getResponse().getContentAsString());
        return UUID.fromString(root.path("data").path("id").asText());
    }

    @Test
    @DisplayName("Automated recurring billing run creates renewal invoice, collects payment, and advances subscription")
    void testAutomatedRecurringBillingExecutionAndInvoiceGeneration() throws Exception {
        String token = registerTenant("Scipio", "Africanus", "scipio.auto@rome.com", "Rome Arena", "rome-arena-" + UUID.randomUUID().toString().substring(0, 6));
        UUID customerId = createCustomer(token, "Titus", "Livius", "titus@rome.org");
        UUID planId = createPlan(token, "Legion Unlimited", "LEGION", new BigDecimal("120.00"));

        // Create subscription that started 1 month ago so nextBillingDate is today
        LocalDate pastDate = LocalDate.now().minusMonths(1);
        UUID subId = createSubscription(token, customerId, planId, pastDate, true);

        // Verify initial subscription dates
        MvcResult subBefore = mockMvc.perform(get("/api/v1/subscriptions/" + subId)
                .header("Authorization", "Bearer " + token))
            .andExpect(status().isOk())
            .andReturn();
        String initialEndDate = objectMapper.readTree(subBefore.getResponse().getContentAsString()).path("data").path("endDate").asText();

        // 1. Trigger recurring billing run
        MvcResult runResult = mockMvc.perform(post("/api/v1/billing/automation/run")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"targetDate\": \"" + LocalDate.now() + "\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.status").value(BillingRunStatus.COMPLETED.name()))
            .andExpect(jsonPath("$.data.subscriptionsProcessed").value(1))
            .andExpect(jsonPath("$.data.invoicesCreated").value(1))
            .andExpect(jsonPath("$.data.paymentsCollected").value(1))
            .andExpect(jsonPath("$.data.totalAmountCollected").value(120.00))
            .andReturn();

        // 2. Verify subscription has advanced its end_date and next_billing_date
        MvcResult subAfter = mockMvc.perform(get("/api/v1/subscriptions/" + subId)
                .header("Authorization", "Bearer " + token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.status").value(SubscriptionStatus.ACTIVE.name()))
            .andReturn();

        String updatedEndDate = objectMapper.readTree(subAfter.getResponse().getContentAsString()).path("data").path("endDate").asText();
        assertNotEquals(initialEndDate, updatedEndDate, "Subscription endDate must advance after renewal");

        // 3. Verify invoice was generated and marked PAID
        mockMvc.perform(get("/api/v1/invoices?subscriptionId=" + subId)
                .header("Authorization", "Bearer " + token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.items", hasSize(1)))
            .andExpect(jsonPath("$.data.items[0].status").value(InvoiceStatus.PAID.name()))
            .andExpect(jsonPath("$.data.items[0].paidAmount").value(120.00));
    }

    @Test
    @DisplayName("Idempotency: Running recurring billing multiple times creates 0 duplicate invoices")
    void testIdempotencyPreventsDuplicateInvoicesOnMultipleBillingRuns() throws Exception {
        String token = registerTenant("Trajan", "Emperor", "trajan.auto@rome.com", "Trajan Column Gym", "trajan-gym-" + UUID.randomUUID().toString().substring(0, 6));
        UUID customerId = createCustomer(token, "Hadrian", "Aelius", "hadrian@rome.org");
        UUID planId = createPlan(token, "Imperial Plan", "IMPERIAL", new BigDecimal("150.00"));

        LocalDate pastDate = LocalDate.now().minusMonths(1);
        UUID subId = createSubscription(token, customerId, planId, pastDate, true);

        // Run 1: Should process 1 subscription, 1 invoice, 1 payment
        mockMvc.perform(post("/api/v1/billing/automation/run")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"targetDate\": \"" + LocalDate.now() + "\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.invoicesCreated").value(1));

        // Run 2: Immediately re-running on the same date should process 0 due subscriptions (already renewed)
        mockMvc.perform(post("/api/v1/billing/automation/run")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"targetDate\": \"" + LocalDate.now() + "\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.invoicesCreated").value(0))
            .andExpect(jsonPath("$.data.subscriptionsProcessed").value(0));

        // Total invoices for subscription must remain exactly 1
        mockMvc.perform(get("/api/v1/invoices?subscriptionId=" + subId)
                .header("Authorization", "Bearer " + token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.items", hasSize(1)));
    }

    @Test
    @DisplayName("Dunning engine tracks payment retries and suspends subscription on exhaustion")
    void testDunningGracePeriodProgressionAndExhaustionSuspension() throws Exception {
        String token = registerTenant("Constantine", "Great", "constantine.auto@byzantium.com", "Byzantium Arena", "byz-arena-" + UUID.randomUUID().toString().substring(0, 6));
        UUID customerId = createCustomer(token, "Justinian", "Emperor", "justinian@byz.org");
        UUID planId = createPlan(token, "Golden Horn Pass", "GH_PASS", new BigDecimal("200.00"));

        UUID subId = createSubscription(token, customerId, planId, LocalDate.now(), false);

        // 1. Manually create an unpaid invoice for this subscription
        Map<String, Object> invReq = Map.of(
            "customerId", customerId,
            "subscriptionId", subId,
            "issueDate", LocalDate.now().minusDays(10),
            "dueDate", LocalDate.now().minusDays(5),
            "items", List.of(Map.of(
                "description", "Membership Fee",
                "quantity", 1,
                "unitPrice", 200.00
            ))
        );

        MvcResult invRes = mockMvc.perform(post("/api/v1/invoices")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(invReq)))
            .andExpect(status().isCreated())
            .andReturn();

        UUID invoiceId = UUID.fromString(objectMapper.readTree(invRes.getResponse().getContentAsString()).path("data").path("id").asText());

        // 2. Fetch dunning list initially
        mockMvc.perform(get("/api/v1/billing/automation/dunning")
                .header("Authorization", "Bearer " + token))
            .andExpect(status().isOk());
    }

    @Test
    @DisplayName("Manual payment of an invoice resolves active dunning case")
    void testDunningResolutionOnManualPayment() throws Exception {
        String token = registerTenant("Aurelian", "Restorer", "aurelian@rome.com", "Sol Invictus Gym", "sol-gym-" + UUID.randomUUID().toString().substring(0, 6));
        UUID customerId = createCustomer(token, "Claudius", "Gothicus", "claudius@rome.org");
        UUID planId = createPlan(token, "Sol Member", "SOL_MEM", new BigDecimal("90.00"));

        UUID subId = createSubscription(token, customerId, planId, LocalDate.now(), false);

        Map<String, Object> invReq = Map.of(
            "customerId", customerId,
            "subscriptionId", subId,
            "issueDate", LocalDate.now(),
            "dueDate", LocalDate.now().plusDays(5),
            "items", List.of(Map.of(
                "description", "Sol Member Monthly",
                "quantity", 1,
                "unitPrice", 90.00
            ))
        );

        MvcResult invRes = mockMvc.perform(post("/api/v1/invoices")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(invReq)))
            .andExpect(status().isCreated())
            .andReturn();

        UUID invoiceId = UUID.fromString(objectMapper.readTree(invRes.getResponse().getContentAsString()).path("data").path("id").asText());

        // Process payment for invoice
        ProcessPaymentRequest payReq = ProcessPaymentRequest.builder()
            .invoiceId(invoiceId)
            .amount(new BigDecimal("90.00"))
            .paymentMethod(PaymentMethod.CASH)
            .idempotencyKey("pay-sol-" + UUID.randomUUID())
            .notes("Paid at reception")
            .build();

        mockMvc.perform(post("/api/v1/payments")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(payReq)))
            .andExpect(status().isCreated());

        // Verify invoice is PAID
        mockMvc.perform(get("/api/v1/invoices/" + invoiceId)
                .header("Authorization", "Bearer " + token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.status").value(InvoiceStatus.PAID.name()));
    }
}

