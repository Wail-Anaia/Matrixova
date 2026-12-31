package com.matrixova.billing.dto;

import com.matrixova.billing.domain.DunningStatus;
import lombok.*;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DunningCaseDto {
    private UUID id;
    private UUID organizationId;
    private UUID subscriptionId;
    private UUID invoiceId;
    private UUID customerId;
    private String customerName;
    private String invoiceNumber;
    private String subscriptionNumber;
    private DunningStatus status;
    private int attemptCount;
    private int maxAttempts;
    private Instant nextRetryAt;
    private Instant lastAttemptAt;
    private String lastErrorMessage;
    private LocalDate gracePeriodEndDate;
    private Instant resolvedAt;
    private Instant createdAt;
    private Instant updatedAt;
}

