package com.matrixova.multitenancy;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.matrixova.auth.dto.RegisterRequest;
import com.matrixova.organization.dto.CreateBranchRequest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class MultiTenantIsolationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    @DisplayName("STRICT MULTI-TENANT ISOLATION: Org A and Org B must be strictly isolated with zero cross-tenant leakage")
    void shouldEnforceStrictMultiTenantIsolation() throws Exception {
        // 1. Register Tenant A
        RegisterRequest registerA = RegisterRequest.builder()
            .firstName("Alice")
            .lastName("OwnerA")
            .email("alice@tenant-a.com")
            .password("Password123!")
            .organizationName("Titan Gym Alpha")
            .organizationSlug("titan-alpha")
            .build();

        MvcResult regResultA = mockMvc.perform(post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(registerA)))
            .andExpect(status().isCreated())
            .andReturn();

        String tokenA = objectMapper.readTree(regResultA.getResponse().getContentAsString())
            .path("data").path("accessToken").asText();
        String orgIdA = objectMapper.readTree(regResultA.getResponse().getContentAsString())
            .path("data").path("activeOrganization").path("id").asText();

        // 2. Register Tenant B
        RegisterRequest registerB = RegisterRequest.builder()
            .firstName("Bob")
            .lastName("OwnerB")
            .email("bob@tenant-b.com")
            .password("Password123!")
            .organizationName("Olympus Fitness Beta")
            .organizationSlug("olympus-beta")
            .build();

        MvcResult regResultB = mockMvc.perform(post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(registerB)))
            .andExpect(status().isCreated())
            .andReturn();

        String tokenB = objectMapper.readTree(regResultB.getResponse().getContentAsString())
            .path("data").path("accessToken").asText();
        String orgIdB = objectMapper.readTree(regResultB.getResponse().getContentAsString())
            .path("data").path("activeOrganization").path("id").asText();

        // 3. Tenant A creates Branch Alpha-1
        CreateBranchRequest branchA = CreateBranchRequest.builder()
            .name("Downtown Branch")
            .code("ALPHA-DT")
            .city("New York")
            .build();

        mockMvc.perform(post("/api/v1/organizations/current/branches")
                .header("Authorization", "Bearer " + tokenA)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(branchA)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.data.code", is("ALPHA-DT")))
            .andExpect(jsonPath("$.data.organizationId", is(orgIdA)));

        // 4. Tenant B creates Branch Beta-1
        CreateBranchRequest branchB = CreateBranchRequest.builder()
            .name("Uptown Branch")
            .code("BETA-UP")
            .city("Chicago")
            .build();

        mockMvc.perform(post("/api/v1/organizations/current/branches")
                .header("Authorization", "Bearer " + tokenB)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(branchB)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.data.code", is("BETA-UP")))
            .andExpect(jsonPath("$.data.organizationId", is(orgIdB)));

        // 5. Query branches as Tenant A -> MUST ONLY see Alpha-1 (ZERO leakage from Beta)
        mockMvc.perform(get("/api/v1/organizations/current/branches")
                .header("Authorization", "Bearer " + tokenA))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data", hasSize(1)))
            .andExpect(jsonPath("$.data[0].code", is("ALPHA-DT")))
            .andExpect(jsonPath("$.data[0].organizationId", is(orgIdA)));

        // 6. Query branches as Tenant B -> MUST ONLY see Beta-1 (ZERO leakage from Alpha)
        mockMvc.perform(get("/api/v1/organizations/current/branches")
                .header("Authorization", "Bearer " + tokenB))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data", hasSize(1)))
            .andExpect(jsonPath("$.data[0].code", is("BETA-UP")))
            .andExpect(jsonPath("$.data[0].organizationId", is(orgIdB)));

        // 7. SECURITY FORGERY ATTEMPT: User A attempts to forge header X-Organization-Id: <Org_B_ID>
        mockMvc.perform(get("/api/v1/organizations/current/branches")
                .header("Authorization", "Bearer " + tokenA)
                .header("X-Organization-Id", orgIdB))
            .andExpect(status().isForbidden());

        // 8. SECURITY FORGERY ATTEMPT: User A attempts to forge header X-Tenant-Id: <Org_B_ID>
        mockMvc.perform(get("/api/v1/organizations/current/branches")
                .header("Authorization", "Bearer " + tokenA)
                .header("X-Tenant-Id", orgIdB))
            .andExpect(status().isForbidden());

        // 9. Query Organization Profile as Tenant A -> MUST see Organization A (not Organization B)
        mockMvc.perform(get("/api/v1/organizations/current")
                .header("Authorization", "Bearer " + tokenA))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.id", is(orgIdA)))
            .andExpect(jsonPath("$.data.name", is("Titan Gym Alpha")));

        // 10. Query Organization Profile as Tenant B -> MUST see Organization B (not Organization A)
        mockMvc.perform(get("/api/v1/organizations/current")
                .header("Authorization", "Bearer " + tokenB))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.id", is(orgIdB)))
            .andExpect(jsonPath("$.data.name", is("Olympus Fitness Beta")));

        // 11. SECURITY BREACH ATTEMPT: Unauthenticated access to protected endpoint
        mockMvc.perform(get("/api/v1/organizations/current/branches"))
            .andExpect(status().isForbidden());
    }
}
