package com.matrixova.billing.domain;

import com.matrixova.shared.domain.TenantBaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "billing_runs")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BillingRun extends TenantBaseEntity {

    @Enumerated(EnumType.STRING)
    @Column(name = "run_type", nullable = false, length = 50)
    private BillingRunType runType;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 50)
    private BillingRunStatus status;

    @Column(name = "target_date", nullable = false)
    private LocalDate targetDate;

    @Builder.Default
    @Column(name = "subscriptions_processed", nullable = false)
    private int subscriptionsProcessed = 0;

    @Builder.Default
    @Column(name = "invoices_created", nullable = false)
    private int invoicesCreated = 0;

    @Builder.Default
    @Column(name = "payments_collected", nullable = false)
    private int paymentsCollected = 0;

    @Builder.Default
    @Column(name = "payments_failed", nullable = false)
    private int paymentsFailed = 0;

    @Builder.Default
    @Column(name = "total_amount_collected", nullable = false, precision = 12, scale = 2)
    private BigDecimal totalAmountCollected = BigDecimal.ZERO;

    @Column(name = "error_summary", columnDefinition = "TEXT")
    private String errorSummary;

    @Column(name = "started_at", nullable = false)
    private Instant startedAt;

    @Column(name = "completed_at")
    private Instant completedAt;
}

