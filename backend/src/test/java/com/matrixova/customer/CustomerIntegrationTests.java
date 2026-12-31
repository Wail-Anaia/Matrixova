package com.matrixova.customer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.matrixova.auth.dto.RegisterRequest;
import com.matrixova.customer.domain.CustomerStatus;
import com.matrixova.customer.dto.CreateCustomerRequest;
import com.matrixova.customer.dto.UpdateCustomerRequest;
import com.matrixova.customer.dto.UpdateCustomerStatusRequest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDate;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CustomerIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    @DisplayName("Should successfully create a customer, auto-generate sequential number, and issue secure QR")
    void shouldCreateCustomerWithAutoNumberAndQr() throws Exception {
        String token = registerTenant("Marcus", "Aurelius", "marcus@rome.com", "GladiatorFitness", "gladiator-fit");

        CreateCustomerRequest request = CreateCustomerRequest.builder()
            .firstName("Maximus")
            .lastName("Decimus")
            .email("maximus@spain.com")
            .phone("+1-555-0199")
            .gender("Male")
            .dateOfBirth(LocalDate.of(1990, 5, 15))
            .addressLine1("123 Roman Colosseum Way")
            .city("Rome")
            .country("Italy")
            .notes("VIP membership inquiry")
            .build();

        MvcResult result = mockMvc.perform(post("/api/v1/customers")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.success", is(true)))
            .andExpect(jsonPath("$.data.id", notNullValue()))
            .andExpect(jsonPath("$.data.customerNumber", matchesPattern("MTR-\\d{6}")))
            .andExpect(jsonPath("$.data.firstName", is("Maximus")))
            .andExpect(jsonPath("$.data.lastName", is("Decimus")))
            .andExpect(jsonPath("$.data.email", is("maximus@spain.com")))
            .andExpect(jsonPath("$.data.status", is("ACTIVE")))
            .andExpect(jsonPath("$.data.addresses", hasSize(1)))
            .andReturn();

        String customerId = objectMapper.readTree(result.getResponse().getContentAsString()).path("data").path("id").asText();

        // Verify QR status
        mockMvc.perform(get("/api/v1/customers/" + customerId + "/qr/status")
                .header("Authorization", "Bearer " + token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.qrToken", startsWith("QR_")))
            .andExpect(jsonPath("$.data.valid", is(true)));
    }

    @Test
    @DisplayName("Should reject duplicate customer email within same organization")
    void shouldRejectDuplicateEmailInSameOrg() throws Exception {
        String token = registerTenant("Leonidas", "Spartan", "leo@sparta.com", "SpartanGym", "spartan-gym");

        CreateCustomerRequest request = CreateCustomerRequest.builder()
            .firstName("Gorgo")
            .lastName("Queen")
            .email("gorgo@sparta.com")
            .build();

        mockMvc.perform(post("/api/v1/customers")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isCreated());

        // Attempt duplicate
        mockMvc.perform(post("/api/v1/customers")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.code", is("CUSTOMER_EMAIL_EXISTS")));
    }

    @Test
    @DisplayName("Should perform database-side multi-criteria search, filtering, and pagination")
    void shouldSearchAndPaginateCustomers() throws Exception {
        String token = registerTenant("Alexander", "Great", "alex@macedon.com", "OlympianFitness", "olympian-fit");

        for (int i = 1; i <= 5; i++) {
            CreateCustomerRequest req = CreateCustomerRequest.builder()
                .firstName("Athlete" + i)
                .lastName("Olympian")
                .email("athlete" + i + "@olympus.com")
                .phone("+1555000" + i)
                .build();

            mockMvc.perform(post("/api/v1/customers")
                    .header("Authorization", "Bearer " + token)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated());
        }

        // Search by query
        mockMvc.perform(get("/api/v1/customers?query=Athlete3&page=0&size=10")
                .header("Authorization", "Bearer " + token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.items", hasSize(1)))
            .andExpect(jsonPath("$.data.items[0].email", is("athlete3@olympus.com")));

        // List all with pagination
        mockMvc.perform(get("/api/v1/customers?page=0&size=3")
                .header("Authorization", "Bearer " + token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.items", hasSize(3)))
            .andExpect(jsonPath("$.data.totalElements", is(5)))
            .andExpect(jsonPath("$.data.totalPages", is(2)));
    }

    @Test
    @DisplayName("Should update customer profile, update status, and rotate QR credential")
    void shouldUpdateProfileStatusAndRotateQr() throws Exception {
        String token = registerTenant("Achilles", "Hero", "achilles@myrmidon.com", "TrojanBox", "trojan-box");

        CreateCustomerRequest create = CreateCustomerRequest.builder()
            .firstName("Patroclus")
            .lastName("Phthia")
            .email("patroclus@greece.com")
            .phone("+1-555-1111")
            .build();

        MvcResult createResult = mockMvc.perform(post("/api/v1/customers")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(create)))
            .andExpect(status().isCreated())
            .andReturn();

        String customerId = objectMapper.readTree(createResult.getResponse().getContentAsString()).path("data").path("id").asText();

        // 1. Update Profile
        UpdateCustomerRequest update = UpdateCustomerRequest.builder()
            .firstName("Patroclus")
            .lastName("Hero")
            .email("patroclus.hero@greece.com")
            .phone("+1-555-2222")
            .notes("Updated phone and last name")
            .build();

        mockMvc.perform(put("/api/v1/customers/" + customerId)
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(update)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.lastName", is("Hero")))
            .andExpect(jsonPath("$.data.email", is("patroclus.hero@greece.com")));

        // 2. Rotate QR Token
        MvcResult rotateResult = mockMvc.perform(post("/api/v1/customers/" + customerId + "/qr/rotate")
                .header("Authorization", "Bearer " + token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.qrToken", startsWith("QR_")))
            .andReturn();

        String newQr = objectMapper.readTree(rotateResult.getResponse().getContentAsString()).path("data").path("qrToken").asText();

        // 3. Update Status to SUSPENDED
        UpdateCustomerStatusRequest statusReq = UpdateCustomerStatusRequest.builder()
            .status(CustomerStatus.SUSPENDED)
            .reason("Temporary medical pause")
            .build();

        mockMvc.perform(patch("/api/v1/customers/" + customerId + "/status")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(statusReq)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.status", is("SUSPENDED")));

        // 4. Verify Customer 360 View
        mockMvc.perform(get("/api/v1/customers/" + customerId + "/360")
                .header("Authorization", "Bearer " + token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.profile.id", is(customerId)))
            .andExpect(jsonPath("$.data.profile.status", is("SUSPENDED")))
            .andExpect(jsonPath("$.data.qrCredential.qrToken", is(newQr)))
            .andExpect(jsonPath("$.data.timeline", hasSize(greaterThanOrEqualTo(1))));
    }

    @Test
    @DisplayName("STRICT MULTI-TENANT ISOLATION: Org A cannot read, update, or rotate QR of Org B customers")
    void shouldEnforceStrictCustomerTenantIsolation() throws Exception {
        // Register Org A
        String tokenA = registerTenant("Alice", "OrgA", "alice@alpha-corp.com", "AlphaFitness", "alpha-fit");
        // Register Org B
        String tokenB = registerTenant("Bob", "OrgB", "bob@beta-corp.com", "BetaFitness", "beta-fit");

        // Org A creates Customer A
        CreateCustomerRequest custA = CreateCustomerRequest.builder()
            .firstName("Customer")
            .lastName("Alpha")
            .email("cust.alpha@corp.com")
            .build();

        MvcResult resA = mockMvc.perform(post("/api/v1/customers")
                .header("Authorization", "Bearer " + tokenA)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(custA)))
            .andExpect(status().isCreated())
            .andReturn();

        String custIdA = objectMapper.readTree(resA.getResponse().getContentAsString()).path("data").path("id").asText();

        // Org B creates Customer B
        CreateCustomerRequest custB = CreateCustomerRequest.builder()
            .firstName("Customer")
            .lastName("Beta")
            .email("cust.beta@corp.com")
            .build();

        MvcResult resB = mockMvc.perform(post("/api/v1/customers")
                .header("Authorization", "Bearer " + tokenB)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(custB)))
            .andExpect(status().isCreated())
            .andReturn();

        String custIdB = objectMapper.readTree(resB.getResponse().getContentAsString()).path("data").path("id").asText();

        // 1. Org A queries list -> MUST ONLY see Cust A
        mockMvc.perform(get("/api/v1/customers")
                .header("Authorization", "Bearer " + tokenA))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.items", hasSize(1)))
            .andExpect(jsonPath("$.data.items[0].id", is(custIdA)));

        // 2. Org B queries list -> MUST ONLY see Cust B
        mockMvc.perform(get("/api/v1/customers")
                .header("Authorization", "Bearer " + tokenB))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.items", hasSize(1)))
            .andExpect(jsonPath("$.data.items[0].id", is(custIdB)));

        // 3. CROSS-TENANT READ: Org A tries to get Cust B -> 404 Not Found
        mockMvc.perform(get("/api/v1/customers/" + custIdB)
                .header("Authorization", "Bearer " + tokenA))
            .andExpect(status().isNotFound());

        // 4. CROSS-TENANT UPDATE: Org A tries to update Cust B -> 404 Not Found
        UpdateCustomerRequest updateReq = UpdateCustomerRequest.builder()
            .firstName("Hacked")
            .lastName("Customer")
            .build();

        mockMvc.perform(put("/api/v1/customers/" + custIdB)
                .header("Authorization", "Bearer " + tokenA)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(updateReq)))
            .andExpect(status().isNotFound());

        // 5. CROSS-TENANT QR ROTATION: Org A tries to rotate Cust B QR -> 404 Not Found
        mockMvc.perform(post("/api/v1/customers/" + custIdB + "/qr/rotate")
                .header("Authorization", "Bearer " + tokenA))
            .andExpect(status().isNotFound());
    }

    private String registerTenant(String first, String last, String email, String orgName, String orgSlug) throws Exception {
        RegisterRequest register = RegisterRequest.builder()
            .firstName(first)
            .lastName(last)
            .email(email)
            .password("SecureP@ss123!")
            .organizationName(orgName)
            .organizationSlug(orgSlug)
            .build();

        MvcResult result = mockMvc.perform(post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(register)))
            .andExpect(status().isCreated())
            .andReturn();

        return objectMapper.readTree(result.getResponse().getContentAsString()).path("data").path("accessToken").asText();
    }
}
