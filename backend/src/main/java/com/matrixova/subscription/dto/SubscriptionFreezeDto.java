package com.matrixova.subscription.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SubscriptionFreezeDto {
    private UUID id;
    private UUID subscriptionId;
    private LocalDate freezeStartDate;
    private LocalDate freezeEndDate;
    private LocalDate actualResumeDate;
    private String reason;
    private UUID approvedBy;
    private Instant createdAt;
}
