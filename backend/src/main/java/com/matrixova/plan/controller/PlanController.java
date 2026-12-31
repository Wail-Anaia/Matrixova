package com.matrixova.plan.controller;

import com.matrixova.plan.dto.CreatePlanRequest;
import com.matrixova.plan.dto.PlanDto;
import com.matrixova.plan.dto.UpdatePlanRequest;
import com.matrixova.plan.service.PlanService;
import com.matrixova.shared.dto.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/plans")
@RequiredArgsConstructor
@Tag(name = "Plans", description = "Membership plan catalog management")
public class PlanController {

    private final PlanService planService;

    @GetMapping
    @PreAuthorize("hasAuthority('PLAN_VIEW') or hasAuthority('PLAN_READ') or hasAuthority('ROLE_ORGANIZATION_OWNER')")
    @Operation(summary = "List tenant plans")
    public ResponseEntity<ApiResponse<List<PlanDto>>> listPlans(
        @RequestParam(value = "activeOnly", defaultValue = "false") boolean activeOnly
    ) {
        List<PlanDto> plans = planService.listPlans(activeOnly);
        return ResponseEntity.ok(ApiResponse.ok(plans));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('PLAN_VIEW') or hasAuthority('PLAN_READ') or hasAuthority('ROLE_ORGANIZATION_OWNER')")
    @Operation(summary = "Get plan by ID")
    public ResponseEntity<ApiResponse<PlanDto>> getPlanById(@PathVariable UUID id) {
        PlanDto plan = planService.getPlanById(id);
        return ResponseEntity.ok(ApiResponse.ok(plan));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('PLAN_CREATE') or hasAuthority('ROLE_ORGANIZATION_OWNER')")
    @Operation(summary = "Create a new membership plan")
    public ResponseEntity<ApiResponse<PlanDto>> createPlan(@Valid @RequestBody CreatePlanRequest request) {
        PlanDto created = planService.createPlan(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(created));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('PLAN_UPDATE') or hasAuthority('ROLE_ORGANIZATION_OWNER')")
    @Operation(summary = "Update membership plan details")
    public ResponseEntity<ApiResponse<PlanDto>> updatePlan(
        @PathVariable UUID id,
        @Valid @RequestBody UpdatePlanRequest request
    ) {
        PlanDto updated = planService.updatePlan(id, request);
        return ResponseEntity.ok(ApiResponse.ok(updated));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAuthority('PLAN_ARCHIVE') or hasAuthority('PLAN_UPDATE') or hasAuthority('ROLE_ORGANIZATION_OWNER')")
    @Operation(summary = "Toggle plan active/inactive status")
    public ResponseEntity<ApiResponse<PlanDto>> toggleStatus(
        @PathVariable UUID id,
        @RequestBody Map<String, Boolean> body
    ) {
        boolean active = body.getOrDefault("active", true);
        PlanDto updated = planService.togglePlanStatus(id, active);
        return ResponseEntity.ok(ApiResponse.ok(updated));
    }
}
