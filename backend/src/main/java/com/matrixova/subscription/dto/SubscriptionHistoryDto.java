package com.matrixova.subscription.dto;

import com.matrixova.subscription.domain.SubscriptionStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SubscriptionHistoryDto {
    private UUID id;
    private UUID subscriptionId;
    private SubscriptionStatus fromStatus;
    private SubscriptionStatus toStatus;
    private String reason;
    private UUID changedBy;
    private Instant createdAt;
}
