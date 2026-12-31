package com.matrixova.subscription.dto;

import com.matrixova.plan.domain.BillingCycle;
import com.matrixova.subscription.domain.SubscriptionStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SubscriptionDto {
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
    private LocalDate gracePeriodEndDate;
    private Instant pausedAt;
    private LocalDate pauseResumeDate;
    private Instant cancelledAt;
    private String cancellationReason;
    private int freezeCountUsed;
    private int freezeDaysUsed;

    // Snapshot pricing & policies
    private BigDecimal price;
    private String currency;
    private BillingCycle billingCycle;
    private int intervalCount;
    private int durationDays;
    private int maxFreezesAllowed;
    private int maxFreezeDaysTotal;
    private int gracePeriodDays;

    private Long version;
    private Instant createdAt;
    private Instant updatedAt;

    private List<SubscriptionFreezeDto> freezes;
    private List<SubscriptionHistoryDto> history;
}
