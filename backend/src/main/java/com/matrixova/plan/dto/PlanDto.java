package com.matrixova.plan.dto;

import com.matrixova.plan.domain.BillingCycle;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PlanDto {
    private UUID id;
    private UUID organizationId;
    private String name;
    private String code;
    private String description;
    private BillingCycle billingCycle;
    private int intervalCount;
    private int durationDays;
    private BigDecimal price;
    private String currency;
    private int gracePeriodDays;
    private int maxFreezesAllowed;
    private int maxFreezeDaysTotal;
    private boolean isActive;
    private Instant createdAt;
    private Instant updatedAt;
    private List<PlanFeatureDto> features;
}
