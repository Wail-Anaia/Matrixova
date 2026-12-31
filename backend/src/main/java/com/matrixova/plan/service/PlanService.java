package com.matrixova.plan.service;

import com.matrixova.plan.domain.Plan;
import com.matrixova.plan.domain.PlanFeature;
import com.matrixova.plan.dto.*;
import com.matrixova.plan.repository.PlanRepository;
import com.matrixova.shared.exception.BusinessException;
import com.matrixova.shared.exception.ResourceNotFoundException;
import com.matrixova.shared.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class PlanService {

    private final PlanRepository planRepository;

    @Transactional(readOnly = true)
    public List<PlanDto> listPlans(boolean activeOnly) {
        UUID organizationId = SecurityUtils.getRequiredTenantId();
        List<Plan> plans = activeOnly
            ? planRepository.findByOrganizationIdAndIsActiveTrue(organizationId)
            : planRepository.findByOrganizationId(organizationId);

        return plans.stream().map(this::mapToDto).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public PlanDto getPlanById(UUID id) {
        UUID organizationId = SecurityUtils.getRequiredTenantId();
        Plan plan = planRepository.findByOrganizationIdAndId(organizationId, id)
            .orElseThrow(() -> new ResourceNotFoundException("Plan", id));

        return mapToDto(plan);
    }

    @Transactional
    public PlanDto createPlan(CreatePlanRequest request) {
        UUID organizationId = SecurityUtils.getRequiredTenantId();

        if (planRepository.existsByOrganizationIdAndCodeIgnoreCase(organizationId, request.getCode().trim())) {
            throw new BusinessException(
                "A plan with code '" + request.getCode() + "' already exists in this organization.",
                "PLAN_CODE_EXISTS",
                HttpStatus.CONFLICT
            );
        }

        Plan plan = Plan.builder()
            .name(request.getName().trim())
            .code(request.getCode().trim().toUpperCase())
            .description(request.getDescription())
            .billingCycle(request.getBillingCycle())
            .intervalCount(request.getIntervalCount())
            .durationDays(request.getDurationDays())
            .price(request.getPrice())
            .currency(request.getCurrency().trim().toUpperCase())
            .gracePeriodDays(request.getGracePeriodDays())
            .maxFreezesAllowed(request.getMaxFreezesAllowed())
            .maxFreezeDaysTotal(request.getMaxFreezeDaysTotal())
            .isActive(true)
            .build();

        plan.setOrganizationId(organizationId);

        if (request.getFeatures() != null && !request.getFeatures().isEmpty()) {
            for (PlanFeatureDto fDto : request.getFeatures()) {
                PlanFeature feature = PlanFeature.builder()
                    .featureName(fDto.getFeatureName())
                    .featureValue(fDto.getFeatureValue())
                    .isIncluded(fDto.isIncluded())
                    .displayOrder(fDto.getDisplayOrder())
                    .build();
                plan.addFeature(feature);
            }
        }

        Plan saved = planRepository.save(plan);
        log.info("Created plan '{}' ({}) for tenant {}", saved.getName(), saved.getCode(), organizationId);
        return mapToDto(saved);
    }

    @Transactional
    public PlanDto updatePlan(UUID id, UpdatePlanRequest request) {
        UUID organizationId = SecurityUtils.getRequiredTenantId();
        Plan plan = planRepository.findByOrganizationIdAndId(organizationId, id)
            .orElseThrow(() -> new ResourceNotFoundException("Plan", id));

        plan.setName(request.getName().trim());
        plan.setDescription(request.getDescription());
        plan.setBillingCycle(request.getBillingCycle());
        plan.setIntervalCount(request.getIntervalCount());
        plan.setDurationDays(request.getDurationDays());
        plan.setPrice(request.getPrice());
        plan.setGracePeriodDays(request.getGracePeriodDays());
        plan.setMaxFreezesAllowed(request.getMaxFreezesAllowed());
        plan.setMaxFreezeDaysTotal(request.getMaxFreezeDaysTotal());

        if (request.getIsActive() != null) {
            plan.setActive(request.getIsActive());
        }

        // Update features
        plan.getFeatures().clear();
        if (request.getFeatures() != null && !request.getFeatures().isEmpty()) {
            for (PlanFeatureDto fDto : request.getFeatures()) {
                PlanFeature feature = PlanFeature.builder()
                    .featureName(fDto.getFeatureName())
                    .featureValue(fDto.getFeatureValue())
                    .isIncluded(fDto.isIncluded())
                    .displayOrder(fDto.getDisplayOrder())
                    .build();
                plan.addFeature(feature);
            }
        }

        Plan saved = planRepository.save(plan);
        log.info("Updated plan '{}' ({}) for tenant {}", saved.getName(), saved.getId(), organizationId);
        return mapToDto(saved);
    }

    @Transactional
    public PlanDto togglePlanStatus(UUID id, boolean active) {
        UUID organizationId = SecurityUtils.getRequiredTenantId();
        Plan plan = planRepository.findByOrganizationIdAndId(organizationId, id)
            .orElseThrow(() -> new ResourceNotFoundException("Plan", id));

        plan.setActive(active);
        Plan saved = planRepository.save(plan);
        log.info("Toggled plan '{}' active state to {} for tenant {}", saved.getId(), active, organizationId);
        return mapToDto(saved);
    }

    public PlanDto mapToDto(Plan plan) {
        List<PlanFeatureDto> featureDtos = plan.getFeatures() != null
            ? plan.getFeatures().stream()
                .map(f -> PlanFeatureDto.builder()
                    .id(f.getId())
                    .featureName(f.getFeatureName())
                    .featureValue(f.getFeatureValue())
                    .isIncluded(f.isIncluded())
                    .displayOrder(f.getDisplayOrder())
                    .build())
                .collect(Collectors.toList())
            : List.of();

        return PlanDto.builder()
            .id(plan.getId())
            .organizationId(plan.getOrganizationId())
            .name(plan.getName())
            .code(plan.getCode())
            .description(plan.getDescription())
            .billingCycle(plan.getBillingCycle())
            .intervalCount(plan.getIntervalCount())
            .durationDays(plan.getDurationDays())
            .price(plan.getPrice())
            .currency(plan.getCurrency())
            .gracePeriodDays(plan.getGracePeriodDays())
            .maxFreezesAllowed(plan.getMaxFreezesAllowed())
            .maxFreezeDaysTotal(plan.getMaxFreezeDaysTotal())
            .isActive(plan.isActive())
            .createdAt(plan.getCreatedAt())
            .updatedAt(plan.getUpdatedAt())
            .features(featureDtos)
            .build();
    }
}
