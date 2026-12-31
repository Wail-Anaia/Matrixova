package com.matrixova.billing.controller;

import com.matrixova.billing.domain.InvoiceStatus;
import com.matrixova.billing.dto.CreateInvoiceRequest;
import com.matrixova.billing.dto.InvoiceDto;
import com.matrixova.billing.dto.InvoiceSearchCriteria;
import com.matrixova.billing.service.InvoiceService;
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
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/invoices")
@RequiredArgsConstructor
@Tag(name = "Invoices", description = "Invoicing and billing management")
public class InvoiceController {

    private final InvoiceService invoiceService;

    @GetMapping
    @PreAuthorize("hasAuthority('INVOICE_VIEW') or hasAuthority('ROLE_ORGANIZATION_OWNER')")
    @Operation(summary = "Search and filter invoices")
    public ResponseEntity<ApiResponse<PageResponse<InvoiceDto>>> searchInvoices(
        @RequestParam(value = "query", required = false) String query,
        @RequestParam(value = "customerId", required = false) UUID customerId,
        @RequestParam(value = "subscriptionId", required = false) UUID subscriptionId,
        @RequestParam(value = "status", required = false) InvoiceStatus status,
        @RequestParam(value = "fromDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
        @RequestParam(value = "toDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
        @RequestParam(value = "page", defaultValue = "0") int page,
        @RequestParam(value = "size", defaultValue = "20") int size,
        @RequestParam(value = "sortBy", defaultValue = "createdAt") String sortBy,
        @RequestParam(value = "sortDir", defaultValue = "desc") String sortDir
    ) {
        Sort sort = sortDir.equalsIgnoreCase("asc") ? Sort.by(sortBy).ascending() : Sort.by(sortBy).descending();
        Pageable pageable = PageRequest.of(page, size, sort);

        InvoiceSearchCriteria criteria = InvoiceSearchCriteria.builder()
            .query(query)
            .customerId(customerId)
            .subscriptionId(subscriptionId)
            .status(status)
            .fromDate(fromDate)
            .toDate(toDate)
            .build();

        PageResponse<InvoiceDto> response = invoiceService.searchInvoices(criteria, pageable);
        return ResponseEntity.ok(ApiResponse.ok(response));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('INVOICE_VIEW') or hasAuthority('ROLE_ORGANIZATION_OWNER')")
    @Operation(summary = "Get invoice by ID")
    public ResponseEntity<ApiResponse<InvoiceDto>> getInvoiceById(@PathVariable UUID id) {
        InvoiceDto dto = invoiceService.getInvoiceById(id);
        return ResponseEntity.ok(ApiResponse.ok(dto));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('INVOICE_CREATE') or hasAuthority('ROLE_ORGANIZATION_OWNER')")
    @Operation(summary = "Create a manual invoice")
    public ResponseEntity<ApiResponse<InvoiceDto>> createInvoice(@Valid @RequestBody CreateInvoiceRequest request) {
        InvoiceDto dto = invoiceService.createInvoice(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(dto));
    }

    @PostMapping("/{id}/void")
    @PreAuthorize("hasAuthority('INVOICE_VOID') or hasAuthority('ROLE_ORGANIZATION_OWNER')")
    @Operation(summary = "Void an unpaid invoice")
    public ResponseEntity<ApiResponse<InvoiceDto>> voidInvoice(@PathVariable UUID id) {
        InvoiceDto dto = invoiceService.voidInvoice(id);
        return ResponseEntity.ok(ApiResponse.ok(dto));
    }
}
