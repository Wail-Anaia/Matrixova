package com.matrixova.plan.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PlanFeatureDto {
    private UUID id;
    private String featureName;
    private String featureValue;
    private boolean isIncluded;
    private int displayOrder;
}
