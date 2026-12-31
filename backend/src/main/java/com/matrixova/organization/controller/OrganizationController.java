package com.matrixova.organization.controller;

import com.matrixova.auth.dto.OrganizationDto;
import com.matrixova.organization.dto.BranchDto;
import com.matrixova.organization.dto.CreateBranchRequest;
import com.matrixova.organization.service.OrganizationService;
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

@RestController
@RequestMapping("/api/v1/organizations")
@RequiredArgsConstructor
@Tag(name = "Organizations & Branches", description = "Endpoints for managing organization profile and branches")
public class OrganizationController {

    private final OrganizationService organizationService;

    @GetMapping("/current")
    @PreAuthorize("hasAuthority('SETTINGS_VIEW') or hasAuthority('ROLE_ORGANIZATION_OWNER')")
    @Operation(summary = "Get current active organization profile", description = "Returns active tenant profile based on authenticated context")
    public ResponseEntity<ApiResponse<OrganizationDto>> getCurrentOrganization() {
        OrganizationDto org = organizationService.getCurrentOrganization();
        return ResponseEntity.ok(ApiResponse.ok(org));
    }

    @GetMapping("/current/branches")
    @PreAuthorize("hasAuthority('BRANCH_VIEW') or hasAuthority('ROLE_ORGANIZATION_OWNER')")
    @Operation(summary = "List branches for current organization", description = "Returns all branches belonging strictly to the active tenant")
    public ResponseEntity<ApiResponse<List<BranchDto>>> getBranches() {
        List<BranchDto> branches = organizationService.getBranches();
        return ResponseEntity.ok(ApiResponse.ok(branches));
    }

    @PostMapping("/current/branches")
    @PreAuthorize("hasAuthority('BRANCH_MANAGE') or hasAuthority('ROLE_ORGANIZATION_OWNER')")
    @Operation(summary = "Create a new branch in current organization", description = "Creates a branch strictly scoped to the active tenant context")
    public ResponseEntity<ApiResponse<BranchDto>> createBranch(@Valid @RequestBody CreateBranchRequest request) {
        BranchDto branch = organizationService.createBranch(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(branch));
    }
}
