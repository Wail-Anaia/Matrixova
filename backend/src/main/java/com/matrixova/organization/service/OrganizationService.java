package com.matrixova.organization.service;

import com.matrixova.auth.dto.OrganizationDto;
import com.matrixova.organization.domain.Branch;
import com.matrixova.organization.domain.Organization;
import com.matrixova.organization.dto.BranchDto;
import com.matrixova.organization.dto.CreateBranchRequest;
import com.matrixova.organization.repository.BranchRepository;
import com.matrixova.organization.repository.OrganizationRepository;
import com.matrixova.shared.exception.BusinessException;
import com.matrixova.shared.exception.ResourceNotFoundException;
import com.matrixova.shared.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class OrganizationService {

    private final OrganizationRepository organizationRepository;
    private final BranchRepository branchRepository;

    @Transactional(readOnly = true)
    public OrganizationDto getCurrentOrganization() {
        UUID tenantId = SecurityUtils.getRequiredTenantId();
        Organization org = organizationRepository.findById(tenantId)
            .orElseThrow(() -> new ResourceNotFoundException("Organization", tenantId));

        return OrganizationDto.builder()
            .id(org.getId())
            .name(org.getName())
            .slug(org.getSlug())
            .currency(org.getCurrency())
            .timezone(org.getTimezone())
            .locale(org.getLocale())
            .logoUrl(org.getLogoUrl())
            .status(org.getStatus())
            .build();
    }

    @Transactional(readOnly = true)
    public List<BranchDto> getBranches() {
        UUID tenantId = SecurityUtils.getRequiredTenantId();
        return branchRepository.findByOrganizationId(tenantId).stream()
            .map(this::mapToBranchDto)
            .collect(Collectors.toList());
    }

    @Transactional
    public BranchDto createBranch(CreateBranchRequest request) {
        UUID tenantId = SecurityUtils.getRequiredTenantId();
        String code = request.getCode().trim().toUpperCase();

        if (branchRepository.findByOrganizationIdAndCode(tenantId, code).isPresent()) {
            throw new BusinessException(
                String.format("Branch with code '%s' already exists in this organization", code),
                "BRANCH_CODE_EXISTS",
                HttpStatus.CONFLICT
            );
        }

        Branch branch = Branch.builder()
            .name(request.getName().trim())
            .code(code)
            .addressLine1(request.getAddressLine1())
            .city(request.getCity())
            .state(request.getState())
            .postalCode(request.getPostalCode())
            .country(request.getCountry())
            .phone(request.getPhone())
            .email(request.getEmail())
            .capacity(request.getCapacity() != null ? request.getCapacity() : 0)
            .isActive(true)
            .build();
        branch.setOrganizationId(tenantId);

        branch = branchRepository.save(branch);
        return mapToBranchDto(branch);
    }

    private BranchDto mapToBranchDto(Branch branch) {
        return BranchDto.builder()
            .id(branch.getId())
            .organizationId(branch.getOrganizationId())
            .name(branch.getName())
            .code(branch.getCode())
            .addressLine1(branch.getAddressLine1())
            .city(branch.getCity())
            .state(branch.getState())
            .postalCode(branch.getPostalCode())
            .country(branch.getCountry())
            .phone(branch.getPhone())
            .email(branch.getEmail())
            .capacity(branch.getCapacity())
            .isActive(branch.isActive())
            .build();
    }
}
