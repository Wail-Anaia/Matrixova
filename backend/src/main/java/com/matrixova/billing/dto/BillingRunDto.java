package com.matrixova.billing.dto;

import com.matrixova.billing.domain.BillingRunStatus;
import com.matrixova.billing.domain.BillingRunType;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BillingRunDto {
    private UUID id;
    private UUID organizationId;
    private BillingRunType runType;
    private BillingRunStatus status;
    private LocalDate targetDate;
    private int subscriptionsProcessed;
    private int invoicesCreated;
    private int paymentsCollected;
    private int paymentsFailed;
    private BigDecimal totalAmountCollected;
    private String errorSummary;
    private Instant startedAt;
    private Instant completedAt;
}

