package com.matrixova.billing.controller;

import com.matrixova.billing.domain.BillingRunType;
import com.matrixova.billing.domain.DunningStatus;
import com.matrixova.billing.dto.BillingRunDto;
import com.matrixova.billing.dto.DunningCaseDto;
import com.matrixova.billing.dto.TriggerBillingRunRequest;
import com.matrixova.billing.repository.BillingRunRepository;
import com.matrixova.billing.service.DunningEngineService;
import com.matrixova.billing.service.RecurringBillingService;
import com.matrixova.shared.dto.ApiResponse;
import com.matrixova.shared.dto.PageResponse;
import com.matrixova.shared.security.SecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/billing/automation")
@RequiredArgsConstructor
@Tag(name = "Billing Automation", description = "Recurring billing cycle execution and dunning management")
public class BillingAutomationController {

    private final RecurringBillingService recurringBillingService;
    private final DunningEngineService dunningEngineService;
    private final BillingRunRepository billingRunRepository;

    @PostMapping("/run")
    @PreAuthorize("hasAuthority('INVOICE_CREATE') or hasAuthority('ROLE_ORGANIZATION_OWNER')")
    @Operation(summary = "Trigger manual recurring billing run for the organization")
    public ResponseEntity<ApiResponse<BillingRunDto>> triggerBillingRun(
        @RequestBody(required = false) TriggerBillingRunRequest request
    ) {
        UUID organizationId = SecurityUtils.getRequiredTenantId();
        LocalDate targetDate = (request != null && request.getTargetDate() != null)
            ? request.getTargetDate()
            : LocalDate.now();

        BillingRunDto result = recurringBillingService.executeRecurringBilling(
            organizationId,
            targetDate,
            BillingRunType.MANUAL_RECURRING
        );
        return ResponseEntity.ok(ApiResponse.ok(result));
    }

    @GetMapping("/runs")
    @PreAuthorize("hasAuthority('INVOICE_VIEW') or hasAuthority('ROLE_ORGANIZATION_OWNER')")
    @Operation(summary = "List billing execution runs")
    public ResponseEntity<ApiResponse<PageResponse<BillingRunDto>>> listBillingRuns(
        @RequestParam(value = "page", defaultValue = "0") int page,
        @RequestParam(value = "size", defaultValue = "20") int size
    ) {
        UUID organizationId = SecurityUtils.getRequiredTenantId();
        Pageable pageable = PageRequest.of(page, size, Sort.by("startedAt").descending());
        Page<BillingRunDto> pageResult = billingRunRepository.findByOrganizationIdOrderByStartedAtDesc(organizationId, pageable)
            .map(recurringBillingService::mapToDto);

        return ResponseEntity.ok(ApiResponse.ok(PageResponse.from(pageResult)));
    }

    @GetMapping("/dunning")
    @PreAuthorize("hasAuthority('INVOICE_VIEW') or hasAuthority('ROLE_ORGANIZATION_OWNER')")
    @Operation(summary = "List dunning cases and grace period statuses")
    public ResponseEntity<ApiResponse<PageResponse<DunningCaseDto>>> listDunningCases(
        @RequestParam(value = "status", required = false) DunningStatus status,
        @RequestParam(value = "page", defaultValue = "0") int page,
        @RequestParam(value = "size", defaultValue = "20") int size
    ) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        PageResponse<DunningCaseDto> response = dunningEngineService.getDunningCases(status, pageable);
        return ResponseEntity.ok(ApiResponse.ok(response));
    }

    @PostMapping("/dunning/{id}/retry")
    @PreAuthorize("hasAuthority('PAYMENT_CREATE') or hasAuthority('ROLE_ORGANIZATION_OWNER')")
    @Operation(summary = "Manually retry a dunning case charge")
    public ResponseEntity<ApiResponse<DunningCaseDto>> retryDunningCase(
        @PathVariable UUID id
    ) {
        DunningCaseDto result = dunningEngineService.retryDunningCase(id);
        return ResponseEntity.ok(ApiResponse.ok(result));
    }
}

