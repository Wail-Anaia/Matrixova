package com.matrixova.subscription.dto;

import com.matrixova.plan.domain.BillingCycle;
import com.matrixova.subscription.domain.SubscriptionStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SubscriptionSummaryDto {
    private UUID id;
    private UUID organizationId;
    private UUID customerId;
    private String customerName;
    private String customerNumber;
    private UUID planId;
    private String planName;
    private String subscriptionNumber;
    private SubscriptionStatus status;
    private LocalDate startDate;
    private LocalDate endDate;
    private LocalDate nextBillingDate;
    private boolean autoRenew;
    private BigDecimal price;
    private String currency;
    private BillingCycle billingCycle;
    private int freezeCountUsed;
    private int freezeDaysUsed;
}
