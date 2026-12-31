package com.matrixova.attendance;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.matrixova.attendance.domain.AttendanceStatus;
import com.matrixova.attendance.dto.ManualCheckInRequest;
import com.matrixova.attendance.dto.QrCheckInRequest;
import com.matrixova.customer.domain.CustomerStatus;
import com.matrixova.customer.dto.CreateCustomerRequest;
import com.matrixova.customer.dto.UpdateCustomerStatusRequest;
import com.matrixova.organization.dto.CreateBranchRequest;
import com.matrixova.plan.domain.BillingCycle;
import com.matrixova.plan.dto.CreatePlanRequest;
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
import java.util.Map;
import java.util.UUID;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public class AttendanceIntegrationTests {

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

    private UUID createBranch(String token, String name, String code, int capacity) throws Exception {
        CreateBranchRequest req = CreateBranchRequest.builder()
            .name(name)
            .code(code)
            .capacity(capacity)
            .city("Olympia")
            .build();

        MvcResult result = mockMvc.perform(post("/api/v1/organizations/current/branches")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
            .andExpect(status().isCreated())
            .andReturn();

        JsonNode root = objectMapper.readTree(result.getResponse().getContentAsString());
        return UUID.fromString(root.path("data").path("id").asText());
    }

    private JsonNode createCustomer(String token, String firstName, String lastName, String email) throws Exception {
        CreateCustomerRequest req = CreateCustomerRequest.builder()
            .firstName(firstName)
            .lastName(lastName)
            .email(email)
            .phone("+1555" + (int)(Math.random() * 899999 + 100000))
            .build();

        MvcResult result = mockMvc.perform(post("/api/v1/customers")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
            .andExpect(status().isCreated())
            .andReturn();

        JsonNode custNode = objectMapper.readTree(result.getResponse().getContentAsString()).path("data");
        String customerId = custNode.path("id").asText();

        MvcResult qrResult = mockMvc.perform(get("/api/v1/customers/" + customerId + "/qr/status")
                .header("Authorization", "Bearer " + token))
            .andExpect(status().isOk())
            .andReturn();

        JsonNode qrNode = objectMapper.readTree(qrResult.getResponse().getContentAsString()).path("data");
        ((com.fasterxml.jackson.databind.node.ObjectNode) custNode).put("qrToken", qrNode.path("qrToken").asText());

        return custNode;
    }

    private UUID createPlan(String token, String name, String code, BigDecimal price) throws Exception {
        CreatePlanRequest req = CreatePlanRequest.builder()
            .name(name)
            .code(code)
            .price(price)
            .currency("USD")
            .billingCycle(BillingCycle.MONTHLY)
            .intervalCount(1)
            .durationDays(30)
            .gracePeriodDays(7)
            .maxFreezesAllowed(2)
            .maxFreezeDaysTotal(30)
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

    private UUID createSubscription(String token, UUID customerId, UUID planId, LocalDate startDate) throws Exception {
        CreateSubscriptionRequest req = CreateSubscriptionRequest.builder()
            .customerId(customerId)
            .planId(planId)
            .startDate(startDate)
            .autoRenew(true)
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
    @DisplayName("Should successfully check-in via QR, handle rapid scan idempotency, and check-out")
    public void testSuccessfulQrCheckInAndCheckOut() throws Exception {
        String token = registerTenant("Leonidas", "King", "leonidas-" + UUID.randomUUID() + "@sparta.com", "Spartan Gym", "spartan-gym-" + UUID.randomUUID());
        UUID branchId = createBranch(token, "Sparta Downtown", "SPARTA_MAIN", 50);

        JsonNode cust = createCustomer(token, "Dilios", "Warrior", "dilios-" + UUID.randomUUID() + "@sparta.com");
        UUID customerId = UUID.fromString(cust.path("id").asText());
        String qrToken = cust.path("qrToken").asText();

        UUID planId = createPlan(token, "Spartan Pro", "SP_PRO_" + UUID.randomUUID().toString().substring(0, 6), new BigDecimal("120.00"));
        createSubscription(token, customerId, planId, LocalDate.now());

        // 1. Initial valid QR check-in
        QrCheckInRequest checkInReq = QrCheckInRequest.builder()
            .qrToken(qrToken)
            .branchId(branchId)
            .build();

        MvcResult checkInResult = mockMvc.perform(post("/api/v1/attendance/check-in/qr")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(checkInReq)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.status").value("APPROVED"))
            .andExpect(jsonPath("$.data.customerName").value("Dilios Warrior"))
            .andExpect(jsonPath("$.data.planName").value("Spartan Pro"))
            .andExpect(jsonPath("$.data.isOpen").value(true))
            .andReturn();

        JsonNode checkInNode = objectMapper.readTree(checkInResult.getResponse().getContentAsString()).path("data");
        UUID attendanceId = UUID.fromString(checkInNode.path("id").asText());

        // 2. Rapid duplicate scan (idempotency check)
        MvcResult rapidResult = mockMvc.perform(post("/api/v1/attendance/check-in/qr")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(checkInReq)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.id").value(attendanceId.toString()))
            .andExpect(jsonPath("$.data.status").value("APPROVED"))
            .andReturn();

        // 3. Check live attendees list
        mockMvc.perform(get("/api/v1/attendance/live")
                .header("Authorization", "Bearer " + token)
                .param("branchId", branchId.toString()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data", hasSize(1)))
            .andExpect(jsonPath("$.data[0].id").value(attendanceId.toString()));

        // 4. Check out by attendance ID
        mockMvc.perform(post("/api/v1/attendance/" + attendanceId + "/check-out")
                .header("Authorization", "Bearer " + token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.status").value("APPROVED"))
            .andExpect(jsonPath("$.data.isOpen").value(false))
            .andExpect(jsonPath("$.data.checkOutTime").isNotEmpty());

        // 5. Subsequent checkout is idempotent
        mockMvc.perform(post("/api/v1/attendance/" + attendanceId + "/check-out")
                .header("Authorization", "Bearer " + token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.id").value(attendanceId.toString()))
            .andExpect(jsonPath("$.data.isOpen").value(false));

        // 6. Live attendees list should now be empty
        mockMvc.perform(get("/api/v1/attendance/live")
                .header("Authorization", "Bearer " + token)
                .param("branchId", branchId.toString()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data", hasSize(0)));
    }

    @Test
    @DisplayName("Should checkout customer using QR token directly")
    public void testCheckOutByQrToken() throws Exception {
        String token = registerTenant("Alexander", "Great", "alex-" + UUID.randomUUID() + "@macedon.com", "Macedon Fitness", "macedon-" + UUID.randomUUID());
        UUID branchId = createBranch(token, "Pella Branch", "PELLA_1", 30);

        JsonNode cust = createCustomer(token, "Hephaestion", "General", "heph-" + UUID.randomUUID() + "@macedon.com");
        UUID customerId = UUID.fromString(cust.path("id").asText());
        String qrToken = cust.path("qrToken").asText();

        UUID planId = createPlan(token, "Royal Gold", "ROYAL_" + UUID.randomUUID().toString().substring(0, 6), new BigDecimal("150.00"));
        createSubscription(token, customerId, planId, LocalDate.now());

        // Check in
        QrCheckInRequest checkInReq = QrCheckInRequest.builder()
            .qrToken(qrToken)
            .branchId(branchId)
            .build();

        mockMvc.perform(post("/api/v1/attendance/check-in/qr")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(checkInReq)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.status").value("APPROVED"));

        // Check out by QR
        mockMvc.perform(post("/api/v1/attendance/check-out/qr")
                .header("Authorization", "Bearer " + token)
                .param("qrToken", qrToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.isOpen").value(false))
            .andExpect(jsonPath("$.data.checkOutTime").isNotEmpty());
    }

    @Test
    @DisplayName("Should deny access when QR token is invalid or belongs to another tenant")
    public void testCrossTenantAndInvalidQrScanDenied() throws Exception {
        String tokenA = registerTenant("OrgA", "Owner", "admin-a-" + UUID.randomUUID() + "@org-a.com", "Athens Gym", "athens-" + UUID.randomUUID());
        UUID branchA = createBranch(tokenA, "Athens Central", "ATH_01", 40);

        String tokenB = registerTenant("OrgB", "Owner", "admin-b-" + UUID.randomUUID() + "@org-b.com", "Thebes Gym", "thebes-" + UUID.randomUUID());
        UUID branchB = createBranch(tokenB, "Thebes Central", "THB_01", 40);

        // Customer in Org A
        JsonNode custA = createCustomer(tokenA, "Socrates", "Philosopher", "socrates-" + UUID.randomUUID() + "@athens.com");
        String qrTokenA = custA.path("qrToken").asText();

        // 1. Invalid random QR scanned in Org A
        QrCheckInRequest invalidReq = QrCheckInRequest.builder()
            .qrToken("QR_NONEXISTENT_999999999")
            .branchId(branchA)
            .build();

        mockMvc.perform(post("/api/v1/attendance/check-in/qr")
                .header("Authorization", "Bearer " + tokenA)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(invalidReq)))
            .andExpect(status().isAccepted())
            .andExpect(jsonPath("$.data.status").value("REJECTED"))
            .andExpect(jsonPath("$.data.rejectionReason").value("INVALID_QR_TOKEN"));

        // 2. Org B attempts to scan Org A's customer QR token -> Denied cross-tenant!
        QrCheckInRequest crossTenantReq = QrCheckInRequest.builder()
            .qrToken(qrTokenA)
            .branchId(branchB)
            .build();

        mockMvc.perform(post("/api/v1/attendance/check-in/qr")
                .header("Authorization", "Bearer " + tokenB)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(crossTenantReq)))
            .andExpect(status().isAccepted())
            .andExpect(jsonPath("$.data.status").value("REJECTED"))
            .andExpect(jsonPath("$.data.rejectionReason").value("INVALID_QR_TOKEN"));
    }

    @Test
    @DisplayName("Should deny access when customer is inactive, suspended, or has no valid subscription")
    public void testCustomerStatusAndSubscriptionAccessRules() throws Exception {
        String token = registerTenant("Pericles", "Leader", "pericles-" + UUID.randomUUID() + "@delian.com", "Delian League", "delian-" + UUID.randomUUID());
        UUID branchId = createBranch(token, "Delos Branch", "DELOS_1", 20);

        JsonNode cust = createCustomer(token, "Alcibiades", "Noble", "alci-" + UUID.randomUUID() + "@delian.com");
        UUID customerId = UUID.fromString(cust.path("id").asText());
        String qrToken = cust.path("qrToken").asText();

        // 1. No subscription -> REJECTED
        QrCheckInRequest scanReq = QrCheckInRequest.builder()
            .qrToken(qrToken)
            .branchId(branchId)
            .build();

        mockMvc.perform(post("/api/v1/attendance/check-in/qr")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(scanReq)))
            .andExpect(status().isAccepted())
            .andExpect(jsonPath("$.data.status").value("REJECTED"))
            .andExpect(jsonPath("$.data.rejectionReason", containsString("NO_ACTIVE_SUBSCRIPTION")));

        // 2. Create subscription and freeze it -> SUBSCRIPTION_PAUSED
        UUID planId = createPlan(token, "Elite Warrior", "ELITE_" + UUID.randomUUID().toString().substring(0, 6), new BigDecimal("100.00"));
        UUID subId = createSubscription(token, customerId, planId, LocalDate.now());

        PauseSubscriptionRequest freezeReq = PauseSubscriptionRequest.builder()
            .freezeStartDate(LocalDate.now())
            .freezeEndDate(LocalDate.now().plusDays(10))
            .reason("Medical rest")
            .build();

        mockMvc.perform(post("/api/v1/subscriptions/" + subId + "/pause")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(freezeReq)))
            .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/attendance/check-in/qr")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(scanReq)))
            .andExpect(status().isAccepted())
            .andExpect(jsonPath("$.data.status").value("REJECTED"))
            .andExpect(jsonPath("$.data.rejectionReason", containsString("SUBSCRIPTION_PAUSED")));

        // 3. Resume subscription -> Access now APPROVED!
        mockMvc.perform(post("/api/v1/subscriptions/" + subId + "/resume")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("reason", "Ready to train"))))
            .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/attendance/check-in/qr")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(scanReq)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.status").value("APPROVED"));

        // Checkout customer
        mockMvc.perform(post("/api/v1/attendance/check-out/qr")
                .header("Authorization", "Bearer " + token)
                .param("qrToken", qrToken))
            .andExpect(status().isOk());

        // 4. Suspend customer lifecycle state -> CUSTOMER_SUSPENDED
        UpdateCustomerStatusRequest statusReq = UpdateCustomerStatusRequest.builder()
            .status(CustomerStatus.SUSPENDED)
            .reason("Policy breach")
            .build();

        mockMvc.perform(patch("/api/v1/customers/" + customerId + "/status")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(statusReq)))
            .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/attendance/check-in/qr")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(scanReq)))
            .andExpect(status().isAccepted())
            .andExpect(jsonPath("$.data.status").value("REJECTED"))
            .andExpect(jsonPath("$.data.rejectionReason", containsString("CUSTOMER_SUSPENDED")));
    }

    @Test
    @DisplayName("Should enforce branch capacity limit and calculate accurate real-time occupancy")
    public void testBranchCapacityAndOccupancyTracking() throws Exception {
        String token = registerTenant("Themistocles", "Admiral", "them-" + UUID.randomUUID() + "@navy.com", "Naval Club", "navy-" + UUID.randomUUID());
        // Capacity strictly set to 1
        UUID branchId = createBranch(token, "Salamis Bay", "SALAMIS_1", 1);

        UUID planId = createPlan(token, "Sailor Pass", "SAILOR_" + UUID.randomUUID().toString().substring(0, 6), new BigDecimal("50.00"));

        JsonNode cust1 = createCustomer(token, "Rowing", "One", "c1-" + UUID.randomUUID() + "@navy.com");
        UUID c1Id = UUID.fromString(cust1.path("id").asText());
        String qr1 = cust1.path("qrToken").asText();
        createSubscription(token, c1Id, planId, LocalDate.now());

        JsonNode cust2 = createCustomer(token, "Rowing", "Two", "c2-" + UUID.randomUUID() + "@navy.com");
        UUID c2Id = UUID.fromString(cust2.path("id").asText());
        String qr2 = cust2.path("qrToken").asText();
        createSubscription(token, c2Id, planId, LocalDate.now());

        // Initial occupancy is 0
        mockMvc.perform(get("/api/v1/attendance/occupancy/" + branchId)
                .header("Authorization", "Bearer " + token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.currentOccupancy").value(0))
            .andExpect(jsonPath("$.data.capacity").value(1))
            .andExpect(jsonPath("$.data.isCapacityExceeded").value(false));

        // 1. Check in customer 1 -> APPROVED
        mockMvc.perform(post("/api/v1/attendance/check-in/qr")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(QrCheckInRequest.builder().qrToken(qr1).branchId(branchId).build())))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.status").value("APPROVED"));

        // Occupancy is now 1 (100% capacity)
        mockMvc.perform(get("/api/v1/attendance/occupancy/" + branchId)
                .header("Authorization", "Bearer " + token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.currentOccupancy").value(1))
            .andExpect(jsonPath("$.data.occupancyRatePercentage").value(100.0))
            .andExpect(jsonPath("$.data.isCapacityExceeded").value(true));

        // 2. Customer 2 scans -> Rejected due to CAPACITY_EXCEEDED
        mockMvc.perform(post("/api/v1/attendance/check-in/qr")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(QrCheckInRequest.builder().qrToken(qr2).branchId(branchId).build())))
            .andExpect(status().isAccepted())
            .andExpect(jsonPath("$.data.status").value("OVER_CAPACITY"))
            .andExpect(jsonPath("$.data.rejectionReason", containsString("CAPACITY_EXCEEDED")));

        // 3. Customer 1 checks out
        mockMvc.perform(post("/api/v1/attendance/check-out/qr")
                .header("Authorization", "Bearer " + token)
                .param("qrToken", qr1))
            .andExpect(status().isOk());

        // 4. Customer 2 scans again -> APPROVED now that slot is freed!
        mockMvc.perform(post("/api/v1/attendance/check-in/qr")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(QrCheckInRequest.builder().qrToken(qr2).branchId(branchId).build())))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.status").value("APPROVED"));

        // 5. Test attendance history endpoint with filters and pagination
        mockMvc.perform(get("/api/v1/attendance/history")
                .header("Authorization", "Bearer " + token)
                .param("branchId", branchId.toString())
                .param("page", "0")
                .param("size", "10"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.items", not(empty())))
            .andExpect(jsonPath("$.data.totalElements", greaterThanOrEqualTo(2)));
    }
}
