package com.matrixova.plan.dto;

import com.matrixova.plan.domain.BillingCycle;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PlanSummaryDto {
    private UUID id;
    private UUID organizationId;
    private String name;
    private String code;
    private BillingCycle billingCycle;
    private int durationDays;
    private BigDecimal price;
    private String currency;
    private boolean isActive;
}
