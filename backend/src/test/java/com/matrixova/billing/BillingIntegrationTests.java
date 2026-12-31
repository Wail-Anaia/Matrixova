package com.matrixova.billing;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.matrixova.billing.domain.InvoiceStatus;
import com.matrixova.billing.domain.PaymentMethod;
import com.matrixova.billing.domain.PaymentStatus;
import com.matrixova.billing.dto.CreateInvoiceItemRequest;
import com.matrixova.billing.dto.CreateInvoiceRequest;
import com.matrixova.billing.dto.ProcessPaymentRequest;
import com.matrixova.customer.dto.CreateCustomerRequest;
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
public class BillingIntegrationTests {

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
            .phone("+1555019999")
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
    @DisplayName("Invoice creation with tax, discount, line items and sequential numbering")
    void testInvoiceCreationWithCalculationsAndSequentialNumbering() throws Exception {
        String token = registerTenant("Alexander", "TheGreat", "alexander.billing@macedon.com", "Macedon Athletics", "macedon-athletics-" + UUID.randomUUID().toString().substring(0, 6));
        UUID customerId = createCustomer(token, "Ptolemy", "Soter", "ptolemy@alexandria.org");

        CreateInvoiceRequest req = CreateInvoiceRequest.builder()
            .customerId(customerId)
            .currency("USD")
            .issueDate(LocalDate.now())
            .dueDate(LocalDate.now().plusDays(15))
            .taxAmount(new BigDecimal("10.00"))
            .discountAmount(new BigDecimal("5.00"))
            .notes("Seasonal training package invoice")
            .items(List.of(
                CreateInvoiceItemRequest.builder()
                    .description("Personal Coaching 5-pack")
                    .quantity(1)
                    .unitPrice(new BigDecimal("100.00"))
                    .build(),
                CreateInvoiceItemRequest.builder()
                    .description("Protein Shakes 10-pack")
                    .quantity(2)
                    .unitPrice(new BigDecimal("15.00"))
                    .build()
            ))
            .build();

        // 1. Create first invoice (subtotal = 100 + 30 = 130, total = 130 + 10 - 5 = 135)
        mockMvc.perform(post("/api/v1/invoices")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.data.invoiceNumber").value("INV-000001"))
            .andExpect(jsonPath("$.data.status").value(InvoiceStatus.ISSUED.name()))
            .andExpect(jsonPath("$.data.subtotal").value(130.00))
            .andExpect(jsonPath("$.data.taxAmount").value(10.00))
            .andExpect(jsonPath("$.data.discountAmount").value(5.00))
            .andExpect(jsonPath("$.data.totalAmount").value(135.00))
            .andExpect(jsonPath("$.data.paidAmount").value(0.00))
            .andExpect(jsonPath("$.data.remainingBalance").value(135.00))
            .andExpect(jsonPath("$.data.items", hasSize(2)));

        // 2. Create second invoice to verify sequence increment
        CreateInvoiceRequest req2 = CreateInvoiceRequest.builder()
            .customerId(customerId)
            .currency("USD")
            .issueDate(LocalDate.now())
            .dueDate(LocalDate.now().plusDays(7))
            .items(List.of(
                CreateInvoiceItemRequest.builder()
                    .description("Locker Rental")
                    .quantity(1)
                    .unitPrice(new BigDecimal("20.00"))
                    .build()
            ))
            .build();

        mockMvc.perform(post("/api/v1/invoices")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req2)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.data.invoiceNumber").value("INV-000002"));
    }

    @Test
    @DisplayName("Process full payment with idempotency protection")
    void testProcessFullPaymentWithIdempotency() throws Exception {
        String token = registerTenant("Leonidas", "King", "leonidas.billing@sparta.com", "Spartan Gym", "spartan-gym-" + UUID.randomUUID().toString().substring(0, 6));
        UUID customerId = createCustomer(token, "Gorgo", "Queen", "gorgo@sparta.org");

        CreateInvoiceRequest invReq = CreateInvoiceRequest.builder()
            .customerId(customerId)
            .currency("USD")
            .issueDate(LocalDate.now())
            .dueDate(LocalDate.now().plusDays(10))
            .items(List.of(
                CreateInvoiceItemRequest.builder()
                    .description("Full Spartan Pass")
                    .quantity(1)
                    .unitPrice(new BigDecimal("250.00"))
                    .build()
            ))
            .build();

        MvcResult invResult = mockMvc.perform(post("/api/v1/invoices")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(invReq)))
            .andExpect(status().isCreated())
            .andReturn();

        UUID invoiceId = UUID.fromString(objectMapper.readTree(invResult.getResponse().getContentAsString()).path("data").path("id").asText());

        String idempotencyKey = "idem-sparta-" + UUID.randomUUID();

        ProcessPaymentRequest payReq = ProcessPaymentRequest.builder()
            .invoiceId(invoiceId)
            .amount(new BigDecimal("250.00"))
            .paymentMethod(PaymentMethod.CASH)
            .idempotencyKey(idempotencyKey)
            .notes("Paid in full at the counter")
            .build();

        // First payment call
        MvcResult payResult = mockMvc.perform(post("/api/v1/payments")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(payReq)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.data.paymentNumber").value("PAY-000001"))
            .andExpect(jsonPath("$.data.amount").value(250.00))
            .andExpect(jsonPath("$.data.status").value(PaymentStatus.SUCCEEDED.name()))
            .andExpect(jsonPath("$.data.paymentMethod").value(PaymentMethod.CASH.name()))
            .andReturn();

        String paymentId = objectMapper.readTree(payResult.getResponse().getContentAsString()).path("data").path("id").asText();

        // Idempotent duplicate call with SAME idempotencyKey
        mockMvc.perform(post("/api/v1/payments")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(payReq)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.data.id").value(paymentId))
            .andExpect(jsonPath("$.data.paymentNumber").value("PAY-000001"));

        // Verify invoice is marked PAID
        mockMvc.perform(get("/api/v1/invoices/" + invoiceId)
                .header("Authorization", "Bearer " + token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.status").value(InvoiceStatus.PAID.name()))
            .andExpect(jsonPath("$.data.paidAmount").value(250.00))
            .andExpect(jsonPath("$.data.remainingBalance").value(0.00));
    }

    @Test
    @DisplayName("Partial payments transition invoice from PARTIALLY_PAID to PAID")
    void testPartialPaymentsAgainstInvoice() throws Exception {
        String token = registerTenant("Pericles", "Strategos", "pericles.billing@athens.com", "Athens Boxing", "athens-boxing-" + UUID.randomUUID().toString().substring(0, 6));
        UUID customerId = createCustomer(token, "Alcibiades", "General", "alcibiades@athens.org");

        CreateInvoiceRequest invReq = CreateInvoiceRequest.builder()
            .customerId(customerId)
            .currency("USD")
            .issueDate(LocalDate.now())
            .dueDate(LocalDate.now().plusDays(30))
            .items(List.of(
                CreateInvoiceItemRequest.builder()
                    .description("Annual Boxing Membership")
                    .quantity(1)
                    .unitPrice(new BigDecimal("500.00"))
                    .build()
            ))
            .build();

        MvcResult invResult = mockMvc.perform(post("/api/v1/invoices")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(invReq)))
            .andExpect(status().isCreated())
            .andReturn();

        UUID invoiceId = UUID.fromString(objectMapper.readTree(invResult.getResponse().getContentAsString()).path("data").path("id").asText());

        // Part 1: Pay 200.00
        ProcessPaymentRequest pay1 = ProcessPaymentRequest.builder()
            .invoiceId(invoiceId)
            .amount(new BigDecimal("200.00"))
            .paymentMethod(PaymentMethod.CREDIT_CARD)
            .idempotencyKey("idem-part-1-" + UUID.randomUUID())
            .build();

        mockMvc.perform(post("/api/v1/payments")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(pay1)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.data.status").value(PaymentStatus.SUCCEEDED.name()));

        mockMvc.perform(get("/api/v1/invoices/" + invoiceId)
                .header("Authorization", "Bearer " + token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.status").value(InvoiceStatus.PARTIALLY_PAID.name()))
            .andExpect(jsonPath("$.data.paidAmount").value(200.00))
            .andExpect(jsonPath("$.data.remainingBalance").value(300.00));

        // Part 2: Pay remaining 300.00
        ProcessPaymentRequest pay2 = ProcessPaymentRequest.builder()
            .invoiceId(invoiceId)
            .amount(new BigDecimal("300.00"))
            .paymentMethod(PaymentMethod.BANK_TRANSFER)
            .idempotencyKey("idem-part-2-" + UUID.randomUUID())
            .build();

        mockMvc.perform(post("/api/v1/payments")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(pay2)))
            .andExpect(status().isCreated());

        mockMvc.perform(get("/api/v1/invoices/" + invoiceId)
                .header("Authorization", "Bearer " + token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.status").value(InvoiceStatus.PAID.name()))
            .andExpect(jsonPath("$.data.paidAmount").value(500.00))
            .andExpect(jsonPath("$.data.remainingBalance").value(0.00));
    }

    @Test
    @DisplayName("Voiding unpaid invoice prevents further payments")
    void testInvoiceVoiding() throws Exception {
        String token = registerTenant("Themistocles", "Archon", "themistocles.billing@salamis.com", "Salamis Naval Academy", "salamis-naval-" + UUID.randomUUID().toString().substring(0, 6));
        UUID customerId = createCustomer(token, "Eurybiades", "Spartan", "eurybiades@salamis.org");

        CreateInvoiceRequest invReq = CreateInvoiceRequest.builder()
            .customerId(customerId)
            .currency("USD")
            .issueDate(LocalDate.now())
            .dueDate(LocalDate.now().plusDays(10))
            .items(List.of(
                CreateInvoiceItemRequest.builder()
                    .description("Rowing Training")
                    .quantity(1)
                    .unitPrice(new BigDecimal("80.00"))
                    .build()
            ))
            .build();

        MvcResult invResult = mockMvc.perform(post("/api/v1/invoices")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(invReq)))
            .andExpect(status().isCreated())
            .andReturn();

        UUID invoiceId = UUID.fromString(objectMapper.readTree(invResult.getResponse().getContentAsString()).path("data").path("id").asText());

        // Void invoice
        mockMvc.perform(post("/api/v1/invoices/" + invoiceId + "/void")
                .header("Authorization", "Bearer " + token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.status").value(InvoiceStatus.VOID.name()));

        // Attempt payment on voided invoice -> fails
        ProcessPaymentRequest payReq = ProcessPaymentRequest.builder()
            .invoiceId(invoiceId)
            .amount(new BigDecimal("80.00"))
            .paymentMethod(PaymentMethod.CASH)
            .idempotencyKey("idem-void-" + UUID.randomUUID())
            .build();

        mockMvc.perform(post("/api/v1/payments")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(payReq)))
            .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Multi-tenant isolation: Tenant B cannot access or settle Tenant A's invoices")
    void testMultiTenantBillingIsolation() throws Exception {
        String tokenA = registerTenant("Miltiades", "General", "miltiades@marathon.com", "Marathon Gym", "marathon-gym-" + UUID.randomUUID().toString().substring(0, 6));
        String tokenB = registerTenant("Darius", "King", "darius@persia.com", "Persia Fitness", "persia-fit-" + UUID.randomUUID().toString().substring(0, 6));

        UUID customerA = createCustomer(tokenA, "Philippides", "Runner", "philippides@marathon.org");

        CreateInvoiceRequest invReq = CreateInvoiceRequest.builder()
            .customerId(customerA)
            .currency("USD")
            .issueDate(LocalDate.now())
            .dueDate(LocalDate.now().plusDays(10))
            .items(List.of(
                CreateInvoiceItemRequest.builder()
                    .description("Marathon Sprint Course")
                    .quantity(1)
                    .unitPrice(new BigDecimal("150.00"))
                    .build()
            ))
            .build();

        MvcResult invResult = mockMvc.perform(post("/api/v1/invoices")
                .header("Authorization", "Bearer " + tokenA)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(invReq)))
            .andExpect(status().isCreated())
            .andReturn();

        UUID invoiceIdA = UUID.fromString(objectMapper.readTree(invResult.getResponse().getContentAsString()).path("data").path("id").asText());

        // Tenant B attempts to read Tenant A's invoice -> 404 NOT FOUND
        mockMvc.perform(get("/api/v1/invoices/" + invoiceIdA)
                .header("Authorization", "Bearer " + tokenB))
            .andExpect(status().isNotFound());

        // Tenant B attempts to pay Tenant A's invoice -> 404 NOT FOUND
        ProcessPaymentRequest payReq = ProcessPaymentRequest.builder()
            .invoiceId(invoiceIdA)
            .amount(new BigDecimal("150.00"))
            .paymentMethod(PaymentMethod.CASH)
            .idempotencyKey("idem-cross-tenant-" + UUID.randomUUID())
            .build();

        mockMvc.perform(post("/api/v1/payments")
                .header("Authorization", "Bearer " + tokenB)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(payReq)))
            .andExpect(status().isNotFound());
    }
}
