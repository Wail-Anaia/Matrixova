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
public class CreatePlanRequest {

    @NotBlank(message = "Plan name is required")
    @Size(max = 255, message = "Plan name cannot exceed 255 characters")
    private String name;

    @NotBlank(message = "Plan code is required")
    @Size(max = 50, message = "Plan code cannot exceed 50 characters")
    private String code;

    private String description;

    @NotNull(message = "Billing cycle is required")
    private BillingCycle billingCycle;

    @Builder.Default
    @Min(value = 1, message = "Interval count must be at least 1")
    private int intervalCount = 1;

    @Min(value = 1, message = "Duration days must be at least 1")
    private int durationDays;

    @NotNull(message = "Price is required")
    @DecimalMin(value = "0.00", message = "Price cannot be negative")
    private BigDecimal price;

    @NotBlank(message = "Currency code is required")
    @Size(min = 3, max = 3, message = "Currency must be a 3-letter ISO code")
    private String currency;

    @Builder.Default
    @Min(value = 0, message = "Grace period days cannot be negative")
    private int gracePeriodDays = 3;

    @Builder.Default
    @Min(value = 0, message = "Max freezes allowed cannot be negative")
    private int maxFreezesAllowed = 1;

    @Builder.Default
    @Min(value = 0, message = "Max freeze days total cannot be negative")
    private int maxFreezeDaysTotal = 30;

    private List<PlanFeatureDto> features;
}
