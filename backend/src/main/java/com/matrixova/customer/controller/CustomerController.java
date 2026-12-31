package com.matrixova.customer.controller;

import com.matrixova.customer.domain.CustomerStatus;
import com.matrixova.customer.dto.*;
import com.matrixova.customer.service.CustomerService;
import com.matrixova.shared.dto.ApiResponse;
import com.matrixova.shared.dto.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/customers")
@RequiredArgsConstructor
@Tag(name = "Customer Management & CRM", description = "Endpoints for managing member profiles, search, 360 view, status lifecycle, and QR credentials")
public class CustomerController {

    private final CustomerService customerService;

    @PostMapping
    @PreAuthorize("hasAuthority('CUSTOMER_CREATE') or hasAuthority('ROLE_ORGANIZATION_OWNER')")
    @Operation(summary = "Register a new customer", description = "Creates a tenant-scoped customer record with concurrency-safe numbering and secure QR credential")
    public ResponseEntity<ApiResponse<CustomerDto>> createCustomer(@Valid @RequestBody CreateCustomerRequest request) {
        CustomerDto customer = customerService.createCustomer(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(customer));
    }

    @GetMapping
    @PreAuthorize("hasAuthority('CUSTOMER_VIEW') or hasAuthority('CUSTOMER_READ') or hasAuthority('ROLE_ORGANIZATION_OWNER')")
    @Operation(summary = "Search and list customers", description = "Server-side dynamic search, filtering by status/branch, sorting, and pagination")
    public ResponseEntity<ApiResponse<PageResponse<CustomerSummaryDto>>> searchCustomers(
        @RequestParam(required = false) String query,
        @RequestParam(required = false) CustomerStatus status,
        @RequestParam(required = false) UUID branchId,
        @RequestParam(required = false) Boolean includeArchived,
        @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        CustomerSearchCriteria criteria = CustomerSearchCriteria.builder()
            .query(query)
            .status(status)
            .branchId(branchId)
            .includeArchived(includeArchived)
            .build();

        Page<CustomerSummaryDto> page = customerService.searchCustomers(criteria, pageable);
        return ResponseEntity.ok(ApiResponse.ok(PageResponse.from(page)));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('CUSTOMER_VIEW') or hasAuthority('CUSTOMER_READ') or hasAuthority('ROLE_ORGANIZATION_OWNER')")
    @Operation(summary = "Get customer profile by ID", description = "Returns complete tenant-isolated customer profile")
    public ResponseEntity<ApiResponse<CustomerDto>> getCustomerById(@PathVariable UUID id) {
        CustomerDto customer = customerService.getCustomerById(id);
        return ResponseEntity.ok(ApiResponse.ok(customer));
    }

    @GetMapping("/{id}/360")
    @PreAuthorize("hasAuthority('CUSTOMER_VIEW') or hasAuthority('CUSTOMER_READ') or hasAuthority('ROLE_ORGANIZATION_OWNER')")
    @Operation(summary = "Get 360 customer profile view", description = "Returns customer profile, active QR credential, timeline history, and subscription/payment summaries")
    public ResponseEntity<ApiResponse<Customer360Dto>> getCustomer360(@PathVariable UUID id) {
        Customer360Dto customer360 = customerService.getCustomer360(id);
        return ResponseEntity.ok(ApiResponse.ok(customer360));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('CUSTOMER_UPDATE') or hasAuthority('ROLE_ORGANIZATION_OWNER')")
    @Operation(summary = "Update customer profile", description = "Updates customer contact details, branch, notes, and emergency contact")
    public ResponseEntity<ApiResponse<CustomerDto>> updateCustomer(
        @PathVariable UUID id,
        @Valid @RequestBody UpdateCustomerRequest request
    ) {
        CustomerDto updated = customerService.updateCustomer(id, request);
        return ResponseEntity.ok(ApiResponse.ok(updated));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAuthority('CUSTOMER_UPDATE') or hasAuthority('ROLE_ORGANIZATION_OWNER')")
    @Operation(summary = "Update customer status", description = "Updates customer lifecycle state (ACTIVE, INACTIVE, SUSPENDED, ARCHIVED)")
    public ResponseEntity<ApiResponse<CustomerDto>> updateCustomerStatus(
        @PathVariable UUID id,
        @Valid @RequestBody UpdateCustomerStatusRequest request
    ) {
        CustomerDto updated = customerService.updateCustomerStatus(id, request.getStatus(), request.getReason());
        return ResponseEntity.ok(ApiResponse.ok(updated));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('CUSTOMER_DELETE') or hasAuthority('CUSTOMER_ARCHIVE') or hasAuthority('ROLE_ORGANIZATION_OWNER')")
    @Operation(summary = "Archive customer record", description = "Performs soft-archival on customer record to preserve historical referential integrity")
    public ResponseEntity<ApiResponse<CustomerDto>> archiveCustomer(
        @PathVariable UUID id,
        @RequestParam(required = false, defaultValue = "Archived via API") String reason
    ) {
        CustomerDto updated = customerService.updateCustomerStatus(id, CustomerStatus.ARCHIVED, reason);
        return ResponseEntity.ok(ApiResponse.ok(updated));
    }

    @PostMapping("/{id}/qr/rotate")
    @PreAuthorize("hasAuthority('CUSTOMER_UPDATE') or hasAuthority('CUSTOMER_QR_ROTATE') or hasAuthority('ROLE_ORGANIZATION_OWNER')")
    @Operation(summary = "Rotate customer QR credential", description = "Generates a fresh cryptographically secure opaque QR token and invalidates previous credential")
    public ResponseEntity<ApiResponse<CustomerQrDto>> rotateQrToken(@PathVariable UUID id) {
        CustomerQrDto qr = customerService.rotateQrToken(id);
        return ResponseEntity.ok(ApiResponse.ok(qr));
    }

    @GetMapping("/{id}/qr/status")
    @PreAuthorize("hasAuthority('CUSTOMER_VIEW') or hasAuthority('CUSTOMER_READ') or hasAuthority('ROLE_ORGANIZATION_OWNER')")
    @Operation(summary = "Get customer QR credential status", description = "Returns active QR token metadata and validity status")
    public ResponseEntity<ApiResponse<CustomerQrDto>> getQrStatus(@PathVariable UUID id) {
        CustomerQrDto qr = customerService.getQrStatus(id);
        return ResponseEntity.ok(ApiResponse.ok(qr));
    }
}
