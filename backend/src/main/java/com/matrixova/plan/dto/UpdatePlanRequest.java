package com.matrixova.plan.dto;

import com.matrixova.plan.domain.BillingCycle;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdatePlanRequest {

    @NotBlank(message = "Plan name is required")
    @Size(max = 255, message = "Plan name cannot exceed 255 characters")
    private String name;

    private String description;

    @NotNull(message = "Billing cycle is required")
    private BillingCycle billingCycle;

    @Min(value = 1, message = "Interval count must be at least 1")
    private int intervalCount;

    @Min(value = 1, message = "Duration days must be at least 1")
    private int durationDays;

    @NotNull(message = "Price is required")
    @DecimalMin(value = "0.00", message = "Price cannot be negative")
    private BigDecimal price;

    @Min(value = 0, message = "Grace period days cannot be negative")
    private int gracePeriodDays;

    @Min(value = 0, message = "Max freezes allowed cannot be negative")
    private int maxFreezesAllowed;

    @Min(value = 0, message = "Max freeze days total cannot be negative")
    private int maxFreezeDaysTotal;

    private Boolean isActive;

    private List<PlanFeatureDto> features;
}
