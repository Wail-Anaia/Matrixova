package com.matrixova.subscription.dto;

import com.matrixova.subscription.domain.SubscriptionStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SubscriptionSearchCriteria {
    private String query;
    private UUID customerId;
    private UUID planId;
    private SubscriptionStatus status;
    private Boolean autoRenew;
}
