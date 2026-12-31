package com.matrixova.billing.controller;

import com.matrixova.billing.domain.PaymentMethod;
import com.matrixova.billing.domain.PaymentStatus;
import com.matrixova.billing.dto.PaymentDto;
import com.matrixova.billing.dto.PaymentSearchCriteria;
import com.matrixova.billing.dto.ProcessPaymentRequest;
import com.matrixova.billing.service.PaymentService;
import com.matrixova.shared.dto.ApiResponse;
import com.matrixova.shared.dto.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/payments")
@RequiredArgsConstructor
@Tag(name = "Payments", description = "Payment processing and transaction management")
public class PaymentController {

    private final PaymentService paymentService;

    @GetMapping
    @PreAuthorize("hasAuthority('PAYMENT_VIEW') or hasAuthority('ROLE_ORGANIZATION_OWNER')")
    @Operation(summary = "Search and filter payments")
    public ResponseEntity<ApiResponse<PageResponse<PaymentDto>>> searchPayments(
        @RequestParam(value = "query", required = false) String query,
        @RequestParam(value = "customerId", required = false) UUID customerId,
        @RequestParam(value = "invoiceId", required = false) UUID invoiceId,
        @RequestParam(value = "status", required = false) PaymentStatus status,
        @RequestParam(value = "paymentMethod", required = false) PaymentMethod paymentMethod,
        @RequestParam(value = "fromDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
        @RequestParam(value = "toDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
        @RequestParam(value = "page", defaultValue = "0") int page,
        @RequestParam(value = "size", defaultValue = "20") int size,
        @RequestParam(value = "sortBy", defaultValue = "createdAt") String sortBy,
        @RequestParam(value = "sortDir", defaultValue = "desc") String sortDir
    ) {
        Sort sort = sortDir.equalsIgnoreCase("asc") ? Sort.by(sortBy).ascending() : Sort.by(sortBy).descending();
        Pageable pageable = PageRequest.of(page, size, sort);

        PaymentSearchCriteria criteria = PaymentSearchCriteria.builder()
            .query(query)
            .customerId(customerId)
            .invoiceId(invoiceId)
            .status(status)
            .paymentMethod(paymentMethod)
            .fromDate(fromDate)
            .toDate(toDate)
            .build();

        PageResponse<PaymentDto> response = paymentService.searchPayments(criteria, pageable);
        return ResponseEntity.ok(ApiResponse.ok(response));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('PAYMENT_VIEW') or hasAuthority('ROLE_ORGANIZATION_OWNER')")
    @Operation(summary = "Get payment by ID")
    public ResponseEntity<ApiResponse<PaymentDto>> getPaymentById(@PathVariable UUID id) {
        PaymentDto dto = paymentService.getPaymentById(id);
        return ResponseEntity.ok(ApiResponse.ok(dto));
    }

    @GetMapping("/invoice/{invoiceId}")
    @PreAuthorize("hasAuthority('PAYMENT_VIEW') or hasAuthority('ROLE_ORGANIZATION_OWNER')")
    @Operation(summary = "Get payments for an invoice")
    public ResponseEntity<ApiResponse<List<PaymentDto>>> getPaymentsByInvoiceId(@PathVariable UUID invoiceId) {
        List<PaymentDto> payments = paymentService.getPaymentsByInvoiceId(invoiceId);
        return ResponseEntity.ok(ApiResponse.ok(payments));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('PAYMENT_CREATE') or hasAuthority('ROLE_ORGANIZATION_OWNER')")
    @Operation(summary = "Process a payment against an invoice")
    public ResponseEntity<ApiResponse<PaymentDto>> processPayment(@Valid @RequestBody ProcessPaymentRequest request) {
        PaymentDto dto = paymentService.processPayment(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(dto));
    }
}
