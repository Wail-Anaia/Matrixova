package com.matrixova.subscription.controller;

import com.matrixova.shared.dto.ApiResponse;
import com.matrixova.shared.dto.PageResponse;
import com.matrixova.subscription.domain.SubscriptionStatus;
import com.matrixova.subscription.dto.*;
import com.matrixova.subscription.service.SubscriptionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/subscriptions")
@RequiredArgsConstructor
@Tag(name = "Subscriptions", description = "Subscription engine and lifecycle state machine")
public class SubscriptionController {

    private final SubscriptionService subscriptionService;

    @GetMapping
    @PreAuthorize("hasAuthority('SUBSCRIPTION_VIEW') or hasAuthority('SUBSCRIPTION_READ') or hasAuthority('ROLE_ORGANIZATION_OWNER')")
    @Operation(summary = "Search and filter subscriptions")
    public ResponseEntity<ApiResponse<PageResponse<SubscriptionSummaryDto>>> searchSubscriptions(
        @RequestParam(value = "query", required = false) String query,
        @RequestParam(value = "customerId", required = false) UUID customerId,
        @RequestParam(value = "planId", required = false) UUID planId,
        @RequestParam(value = "status", required = false) SubscriptionStatus status,
        @RequestParam(value = "autoRenew", required = false) Boolean autoRenew,
        @RequestParam(value = "page", defaultValue = "0") int page,
        @RequestParam(value = "size", defaultValue = "20") int size,
        @RequestParam(value = "sortBy", defaultValue = "createdAt") String sortBy,
        @RequestParam(value = "sortDir", defaultValue = "desc") String sortDir
    ) {
        Sort sort = sortDir.equalsIgnoreCase("asc") ? Sort.by(sortBy).ascending() : Sort.by(sortBy).descending();
        Pageable pageable = PageRequest.of(page, size, sort);

        SubscriptionSearchCriteria criteria = SubscriptionSearchCriteria.builder()
            .query(query)
            .customerId(customerId)
            .planId(planId)
            .status(status)
            .autoRenew(autoRenew)
            .build();

        PageResponse<SubscriptionSummaryDto> response = subscriptionService.searchSubscriptions(criteria, pageable);
        return ResponseEntity.ok(ApiResponse.ok(response));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('SUBSCRIPTION_VIEW') or hasAuthority('SUBSCRIPTION_READ') or hasAuthority('ROLE_ORGANIZATION_OWNER')")
    @Operation(summary = "Get detailed subscription by ID")
    public ResponseEntity<ApiResponse<SubscriptionDto>> getSubscriptionById(@PathVariable UUID id) {
        SubscriptionDto subscription = subscriptionService.getSubscriptionById(id);
        return ResponseEntity.ok(ApiResponse.ok(subscription));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('SUBSCRIPTION_CREATE') or hasAuthority('ROLE_ORGANIZATION_OWNER')")
    @Operation(summary = "Create a new subscription for a customer")
    public ResponseEntity<ApiResponse<SubscriptionDto>> createSubscription(
        @Valid @RequestBody CreateSubscriptionRequest request
    ) {
        SubscriptionDto created = subscriptionService.createSubscription(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(created));
    }

    @PostMapping("/{id}/pause")
    @PreAuthorize("hasAuthority('SUBSCRIPTION_PAUSE') or hasAuthority('SUBSCRIPTION_UPDATE') or hasAuthority('ROLE_ORGANIZATION_OWNER')")
    @Operation(summary = "Pause/freeze an active subscription")
    public ResponseEntity<ApiResponse<SubscriptionDto>> pauseSubscription(
        @PathVariable UUID id,
        @Valid @RequestBody PauseSubscriptionRequest request
    ) {
        SubscriptionDto paused = subscriptionService.pauseSubscription(id, request);
        return ResponseEntity.ok(ApiResponse.ok(paused));
    }

    @PostMapping("/{id}/resume")
    @PreAuthorize("hasAuthority('SUBSCRIPTION_RESUME') or hasAuthority('SUBSCRIPTION_UPDATE') or hasAuthority('ROLE_ORGANIZATION_OWNER')")
    @Operation(summary = "Resume a paused subscription")
    public ResponseEntity<ApiResponse<SubscriptionDto>> resumeSubscription(
        @PathVariable UUID id,
        @RequestBody(required = false) Map<String, String> body
    ) {
        String reason = body != null ? body.get("reason") : "Resumed by operator";
        SubscriptionDto resumed = subscriptionService.resumeSubscription(id, reason);
        return ResponseEntity.ok(ApiResponse.ok(resumed));
    }

    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasAuthority('SUBSCRIPTION_CANCEL') or hasAuthority('SUBSCRIPTION_DELETE') or hasAuthority('ROLE_ORGANIZATION_OWNER')")
    @Operation(summary = "Cancel a subscription")
    public ResponseEntity<ApiResponse<SubscriptionDto>> cancelSubscription(
        @PathVariable UUID id,
        @RequestBody(required = false) CancelSubscriptionRequest request
    ) {
        CancelSubscriptionRequest req = request != null ? request : CancelSubscriptionRequest.builder().immediate(true).build();
        SubscriptionDto cancelled = subscriptionService.cancelSubscription(id, req);
        return ResponseEntity.ok(ApiResponse.ok(cancelled));
    }
}
